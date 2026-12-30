package lu.kbra.pclib.db.base;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.boot.autoconfigure.AutoConfigurationPackages;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.fasterxml.jackson.databind.ObjectMapper;

import lu.kbra.pclib.db.ProtocolConfig;
import lu.kbra.pclib.db.base.MoreTypeFactory.Age;
import lu.kbra.pclib.db.base.MoreTypeFactory.AgeType;
import lu.kbra.pclib.db.config.DatabaseInitializerAutoConfig;
import lu.kbra.pclib.db.config.PCLibDBAutoConfiguration;
import lu.kbra.pclib.db.config.PCLibDBProperties;
import lu.kbra.pclib.db.config.PCLibDBRegistrarAutoConfiguration;
import lu.kbra.pclib.db.connector.impl.DatabaseConnectorFactory;
import lu.kbra.pclib.db.dbms.SQLiteStructureVisitor;
import lu.kbra.pclib.db.domain.db.meta.DefaultDatabaseHints;
import lu.kbra.pclib.db.exception.NoMatchingTypeFoundException;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.registrar.SQLQueryableRegistrar;
import lu.kbra.pclib.db.table.AbstractDBTable;
import lu.kbra.pclib.db.type.ArrayColumnType;
import lu.kbra.pclib.db.utils.DatabaseQueryableHookTemplate;
import lu.kbra.pclib.db.utils.DelegatingHintOwner;
import lu.kbra.pclib.db.utils.impl.DatabaseEntryUtils;
import lu.kbra.pclib.db.utils.impl.ProxyDatabaseEntryUtils;

import mysql.MySQL;
import postgres.PostgreSQL;
import shared.CaptureRule;
import sqlite.SQLite;

public class PCLibDBSpringTest {

	static {
		MySQL.start();
		PostgreSQL.start();
	}

	static Stream<Arguments> queryProtocols() throws IOException {
		final Path sqliteDir = Files.createTempDirectory(SQLite.createTempDirectory(), "spring-query-");

		return Stream.of(Arguments.of(ProtocolConfig.mysql()),
				Arguments.of(ProtocolConfig.postgres()),
				Arguments.of(ProtocolConfig.sqlite(sqliteDir)));
	}

	private static void assertPersonName(final Optional<PersonData> person, final String name) {
		Assertions.assertThat(person).isPresent();
		Assertions.assertThat(person.get().name).isEqualTo(name);
	}

	private static void assertPersonQueryMethods(final PersonTable people) {
		final PersonData alpha = people.insertAndReload(new PersonData("query-alpha"));
		final PersonData beta = people.insertAndReload(new PersonData("query-beta"));
		final PersonData gamma = people.insertAndReload(new PersonData("query-gamma"));
		people.insertAndReload(new PersonData("other-delta"));

		PCLibDBSpringTest.assertPersonName(people.byName("query-alpha"), "query-alpha");
		PCLibDBSpringTest.assertPersonName(people.byNameWithExplicitSql("query-beta"), "query-beta");
		PCLibDBSpringTest.assertPersonName(people.byNameWithHalfExplicitSql("query-beta"), "query-beta");
		PCLibDBSpringTest.assertPersonName(people.byNameWithHalfExplicitCondition("query-beta"), "query-beta");
		PCLibDBSpringTest.assertPersonName(people.byNameWithParam("query-gamma"), "query-gamma");

		Assertions.assertThat(people.byName("missing")).isEmpty();
		Assertions.assertThat(people.byNameWithExplicitSql("missing")).isEmpty();
		Assertions.assertThat(people.byNameWithParam("missing")).isEmpty();

		Assertions.assertThat(people.byNameLike("query-%"))
				.extracting(person -> person.name)
				.containsExactlyInAnyOrder("query-alpha", "query-beta", "query-gamma");

		Assertions.assertThat(people.orderedByIdDesc(null, 2, 1))
				.extracting(person -> person.name)
				.containsExactly("query-gamma", "query-beta");

		Assertions.assertThat(people.orderedByIdDesc("query-beta", 10, 0)).extracting(person -> person.name).containsExactly("query-beta");

		Assertions.assertThat(people.nameValueByName("query-alpha")).isEqualTo("query-alpha");
		Assertions.assertThat(people.nameValueByName("query-beta")).isEqualTo("query-beta");

		Assertions.assertThat(people.optionalNameValueByName("query-gamma")).contains("query-gamma");
		Assertions.assertThat(people.optionalNameValueByName("missing")).isEmpty();

		Assertions.assertThat(people.nameValuesByNameLike("query-%")).containsExactly("query-alpha", "query-beta", "query-gamma");

		Assertions.assertThat(people.nameValuesByNameLike("missing-%")).isEmpty();

		Assertions.assertThat(people.countByNameLike("query-%")).isEqualTo(3);
		Assertions.assertThat(people.countByNameLike("other-%")).isEqualTo(1);
		Assertions.assertThat(people.countByNameLike("missing-%")).isZero();

		Assertions.assertThat(people.idValueByName("query-alpha")).isEqualTo(alpha.id);
		Assertions.assertThat(people.idValueByName("query-beta")).isEqualTo(beta.id);
		Assertions.assertThat(people.idValueByName("query-gamma")).isEqualTo(gamma.id);
	}

	private static void assertUserAndAuditQueryMethods(final UserTable users, final AuditLogTable auditLog) {
		users.insertAndReload(new UserData("query-user", "query-pass"));
		auditLog.insertAndReload(new AuditLogData("query-audit"));

		Assertions.assertThat(users.byName("query-user")).isPresent();
		Assertions.assertThat(users.byName("missing-user")).isEmpty();
		Assertions.assertThat(auditLog.byEvent("query-audit")).isPresent();
		Assertions.assertThat(auditLog.byEvent("missing-audit")).isEmpty();
	}

	private static void dropAll(final Map<String, AbstractDBTable> tables, final Map<String, Database> databases) {
		tables.values().forEach(table -> {
			try {
				table.drop();
			} catch (final RuntimeException ignored) {
			}
		});
		databases.values().forEach(db -> {
			try {
				db.drop();
			} catch (final RuntimeException ignored) {
			}
		});
	}

	@Test
	void autoConfigLoadsMultipleConnectorsTablesAndDatabases() {
		final String peopleName = "pclib_spring_people_" + System.nanoTime();
		final String auditDbName = "pclib_spring_audit_" + System.nanoTime();

		new ApplicationContextRunner()
				.withInitializer(context -> AutoConfigurationPackages.register((BeanDefinitionRegistry) context,
						PCLibDBSpringTest.class.getPackageName()))
				.withUserConfiguration(DBConfiguration.class)
				.withConfiguration(AutoConfigurations.of(PCLibDBAutoConfiguration.class,
						PCLibDBRegistrarAutoConfiguration.class,
						DatabaseInitializerAutoConfig.class,
						ConfigurationPropertiesAutoConfiguration.class))
				.withBean(ApplicationConversionService.class, ApplicationConversionService::new)
				.withBean(ObjectMapper.class, ObjectMapper::new)
				.withPropertyValues("pclib.db.enabled=true",
						"pclib.db.people.qualifier=people",
						"pclib.db.people.protocol=mysql",
						"pclib.db.people.host=localhost",
						"pclib.db.people.username=" + MySQL.USER,
						"pclib.db.people.password=" + MySQL.PASS,
						"pclib.db.people.name=" + peopleName,
						"pclib.db.people.port=" + MySQL.getPort(),
						"pclib.db.auditDb.protocol=mysql",
						"pclib.db.auditDb.host=localhost",
						"pclib.db.auditDb.username=" + MySQL.USER,
						"pclib.db.auditDb.password=" + MySQL.PASS,
						"pclib.db.auditDb.name=" + auditDbName,
						"pclib.db.auditDb.port=" + MySQL.getPort(),
						"pclib.db.people.hints." + DefaultDatabaseHints.APPLICATION_VERSION + "=0.69.420")
				.run(context -> {
					Assertions.assertThat(context).hasSingleBean(SQLQueryableRegistrar.class);

					Assertions.assertThat(context).hasBean("people");
					Assertions.assertThat(context).hasBean("auditDb");
					Assertions.assertThat(context).hasBean("peopleConnector");
					Assertions.assertThat(context).hasBean("auditDbConnector");
					Assertions.assertThat(context).hasBean("peopleDatabaseEntryUtils");
					Assertions.assertThat(context).hasBean("auditDbDatabaseEntryUtils");
					Assertions.assertThat(context).hasBean("templateTable");
					Assertions.assertThat(context).hasBean("template2Template");
					Assertions.assertThat(context).hasBean("template2");

					Assertions.assertThat(context).hasSingleBean(PersonTable.class);
					Assertions.assertThat(context).hasSingleBean(UserTable.class);
					Assertions.assertThat(context).hasSingleBean(AuditLogTable.class);

					final PCLibDBProperties properties = context.getBean(PCLibDBProperties.class);
					Assertions.assertThat(properties.isEnabled()).isTrue();
					Assertions.assertThat(properties.getConnectors()).containsOnlyKeys("people", "auditDb");
					Assertions.assertThat(properties.getRequiredConnector("people").getQualifier()).isEqualTo("people");
					Assertions.assertThat(properties.getRequiredConnector("people").getCustomHints())
							.hasEntrySatisfying(DefaultDatabaseHints.APPLICATION_VERSION, (Consumer<? super Object>) "0.69.420"::equals);
					Assertions.assertThat(properties.getRequiredConnector("auditDb").getQualifier()).isEqualTo("auditDb");

					final Map<String, Database> databases = context.getBeansOfType(Database.class);
					Assertions.assertThat(databases).containsOnlyKeys("people", "auditDb");
					Assertions.assertThat(databases.get("people").getDatabaseName()).isEqualTo(peopleName);
					Assertions.assertThat(databases.get("people").getCustomHints())
							.hasEntrySatisfying(DefaultDatabaseHints.APPLICATION_VERSION, (Consumer<? super Object>) "0.69.420"::equals);
					Assertions.assertThat(databases.get("people").getStructure().getStringHint(DefaultDatabaseHints.APPLICATION_VERSION))
							.isEqualTo("0.69.420");
					Assertions.assertThat(databases.get("auditDb").getDatabaseName()).isEqualTo(auditDbName);

					Assertions.assertThat(context.getBeansOfType(DatabaseConnectorFactory.class))
							.containsOnlyKeys("peopleConnector", "auditDbConnector");

					final DatabaseEntryUtils peopleEntryUtils = context.getBean("peopleDatabaseEntryUtils", DatabaseEntryUtils.class);
					final ProxyDatabaseEntryUtils auditEntryUtils = context.getBean("auditDbDatabaseEntryUtils",
							ProxyDatabaseEntryUtils.class);

					Assertions.assertThat(peopleEntryUtils).isNotNull();
					Assertions.assertThat(auditEntryUtils).isNotNull();

					try {
						final PersonTable people = context.getBean(PersonTable.class);
						final UserTable users = context.getBean(UserTable.class);
						final AuditLogTable auditLog = context.getBean(AuditLogTable.class);
						final CarTable cars = context.getBean(CarTable.class);

						Arrays.stream(users.getStructure().getColumns())
								.filter(t -> "randomData".equals(t.getLocalName()))
								.findFirst()
								.ifPresentOrElse(c -> Assertions.assertThat(c.getType()).isInstanceOf(ArrayColumnType.class),
										() -> Assertions.assertThat(false));

						Assertions.assertThat(people.getDatabase()).isSameAs(databases.get("people"));
						Assertions.assertThat(users.getDatabase()).isSameAs(databases.get("people"));
						Assertions.assertThat(auditLog.getDatabase()).isSameAs(databases.get("auditDb"));

						Assertions.assertThat(people.count()).isEqualTo(people.truncate());
						Assertions.assertThat(users.count()).isEqualTo(users.truncate());
						Assertions.assertThat(auditLog.count()).isEqualTo(auditLog.clear());

						Assertions.assertThatThrownBy(() -> auditLog.ctor(null));
						Assertions.assertThatThrownBy(() -> cars.ctor(null));

						people.insertAndReload(new PersonData("person-1"));
						people.insertAndReload(new PersonData("person-2"));
						users.insertAndReload(new UserData("user-1", "pass-1"));
						Assertions
								.assertThat(users.load(new UserData(
										users.insertAndReload(new UserData("user-1x", "pass-1x", new String[] { "randomJunk", "blubli" }))
												.getId())))
								.satisfies(i -> Assertions.assertThat(i.randomData).isNotNull(),
										i -> Assertions.assertThat(i.randomData).hasSize(2),
										i -> Assertions.assertThat(i.randomData[0]).isEqualTo("randomJunk"),
										i -> Assertions.assertThat(i.randomData[1]).isEqualTo("blubli"));

						final AuditLogData auditLogData = auditLog.insertAndReload(new AuditLogData("audit-1"));

						{
							final CaptureRule captureRule = context.getBean(CaptureRule.class);
							final CarData carData = cars.insertAndReload(new CarData(0, auditLogData.getId()));

							List<CarData> list;
							{
								list = cars.byOwnerId(auditLogData.getId());
								System.out.println(captureRule.getLast());
								System.out.println(list);
								Assertions.assertThat(list).hasSize(1);
								Assertions.assertThat(list.get(0)).isNotNull();
								Assertions.assertThat(list.get(0).getCarId()).isEqualTo(carData.getCarId());
								Assertions.assertThat(list.get(0).getPersonId()).isEqualTo(auditLogData.getId());

								list = cars.byOwnerId(auditLogData);
								System.out.println(captureRule.getLast());
								System.out.println(list);
								Assertions.assertThat(list).hasSize(1);
								Assertions.assertThat(list.get(0)).isNotNull();
								Assertions.assertThat(list.get(0).getCarId()).isEqualTo(carData.getCarId());
								Assertions.assertThat(list.get(0).getPersonId()).isEqualTo(auditLogData.getId());
							}

							{
								list = auditLog.carsByOwnerId(auditLogData.getId());
								System.out.println(captureRule.getLast());
								System.out.println(list);
								Assertions.assertThat(list).hasSize(1);
								Assertions.assertThat(list.get(0)).isNotNull();
								Assertions.assertThat(list.get(0).getCarId()).isEqualTo(carData.getCarId());
								Assertions.assertThat(list.get(0).getPersonId()).isEqualTo(auditLogData.getId());

								list = auditLog.carsByOwnerId(auditLogData);
								System.out.println(captureRule.getLast());
								System.out.println(list);
								Assertions.assertThat(list).hasSize(1);
								Assertions.assertThat(list.get(0)).isNotNull();
								Assertions.assertThat(list.get(0).getCarId()).isEqualTo(carData.getCarId());
								Assertions.assertThat(list.get(0).getPersonId()).isEqualTo(auditLogData.getId());
							}
						}

						System.out.println(cars.getDatabaseEntryUtils().getEntryInstanceProvider().toTreeString());
						System.out.println(people.getDatabaseEntryUtils().getEntryInstanceProvider().toTreeString());

						Assertions.assertThat(people.byName("person-1")).satisfies(Optional::isPresent);
						Assertions.assertThat(people.byName("person-2")).satisfies(Optional::isPresent);
						Assertions.assertThat(people.byName("person-3")).satisfies(Optional::isEmpty);

						Assertions.assertThat(people.byAnyName(new String[] { "person-1", "person-2", "person-3" }))
								.satisfies(Optional::isPresent);
						Assertions.assertThat(people.byAnyNameList(Arrays.asList("person-1", "person-2", "person-3")))
								.satisfies(Optional::isPresent);

						Assertions.assertThat(people.nameValueByName("person-1")).isEqualTo("person-1");
						Assertions.assertThat(people.optionalNameValueByName("person-2")).contains("person-2");
						Assertions.assertThat(people.optionalNameValueByName("person-3")).isEmpty();

						Assertions.assertThat(users.byName("user-1")).satisfies(Optional::isPresent);
						Assertions.assertThat(users.byName("user-2")).satisfies(Optional::isEmpty);

						Assertions.assertThat(auditLog.byEvent("audit-1")).satisfies(Optional::isPresent);
						Assertions.assertThat(auditLog.byEvent("audit-2")).satisfies(Optional::isEmpty);

						Assertions.assertThat(people.allStream().count()).isGreaterThan(0);
						Assertions.assertThat(people.allIterator().next()).isNotNull();
						Assertions.assertThat(people.allEnumeration().nextElement()).isNotNull();
						Assertions.assertThat(people.firstMono().blockOptional(Duration.ofSeconds(1)).get()).isNotNull();
						Assertions.assertThat(people.allFlux().toStream().count()).isGreaterThan(0);
						Assertions.assertThat(people.firstNextTask().run()).isNotNull();

						Assertions.assertThat(people.allStreamCached().count()).isGreaterThan(0);
						Assertions.assertThat(people.allIteratorCached().next()).isNotNull();
						Assertions.assertThat(people.allEnumerationCached().nextElement()).isNotNull();
						Assertions.assertThat(people.allFluxCached().toStream().count()).isGreaterThan(0);
					} finally {
						PCLibDBSpringTest.dropAll(context.getBeansOfType(AbstractDBTable.class), context.getBeansOfType(Database.class));
					}
				});
	}

	@ParameterizedTest(name = "@Query methods work on {0}")
	@MethodSource("queryProtocols")
	void queryMethodsWorkForAllProtocols(final ProtocolConfig protocol) {
		final String peopleName = "pclib_spring_query_people_" + System.nanoTime();
		final String auditDbName = "pclib_spring_query_audit_" + System.nanoTime();

		try {
			System.setProperty(SQLiteStructureVisitor.CLEAR_INSTEAD_OF_TRUNCATE_PROPERTY, Boolean.TRUE.toString());

			new ApplicationContextRunner()
					.withInitializer(context -> AutoConfigurationPackages.register((BeanDefinitionRegistry) context, "lu.kbra.pclib"))
					.withUserConfiguration(DBConfiguration.class)
					.withConfiguration(AutoConfigurations.of(PCLibDBAutoConfiguration.class,
							PCLibDBRegistrarAutoConfiguration.class,
							DatabaseInitializerAutoConfig.class,
							ConfigurationPropertiesAutoConfiguration.class))
					.withBean(ApplicationConversionService.class, ApplicationConversionService::new)
					.withBean(ObjectMapper.class, ObjectMapper::new)
					.withBean(MoreTypeFactory.class, MoreTypeFactory::new)
					.withPropertyValues(protocol.properties("people", "people", peopleName))
					.withPropertyValues(protocol.properties("auditDb", "auditDb", auditDbName))
					.run(context -> {
						try {
							Assertions.assertThat(context).hasSingleBean(DatabaseQueryableHookTemplate.class);

							context.getBeansOfType(Database.class).values().forEach(db -> {
								if (!db.getDatabaseEntryUtils().matchesDbmsQualifier("mysql")) {
									return;
								}

								Assertions.assertThat(db.getDatabaseEntryUtils().getQueryableHookManager().getDatabaseEntryRules())
										.isNotEmpty();

								db.getViews().forEach(v -> {
									Assertions.assertThat(v.getQueryableHookManager().getDatabaseEntryRules()).isEmpty();
									Assertions.assertThat(v.getQueryableHookManager().getParent()).isNotNull();
									Assertions.assertThat(v.getQueryableHookManager().getParent().getDatabaseEntryRules()).isNotEmpty();
								});
								db.getTables().forEach(v -> {
									Assertions.assertThat(v.getQueryableHookManager().getDatabaseEntryRules()).isEmpty();
									Assertions.assertThat(v.getQueryableHookManager().getParent()).isNotNull();
									Assertions.assertThat(v.getQueryableHookManager().getParent().getDatabaseEntryRules()).isNotEmpty();
								});
							});

							final PersonTable people = context.getBean(PersonTable.class);
							final UserTable users = context.getBean(UserTable.class);
							final AuditLogTable auditLog = context.getBean(AuditLogTable.class);

							people.insertAndReload(new PersonData("person-1"));
							people.insertAndReload(new PersonData("person-2"));
							users.insertAndReload(new UserData("user-1", "pass-1"));
							auditLog.insertAndReload(new AuditLogData("audit-1"));

							Assertions.assertThat(people.count()).isEqualTo(people.truncate());
							Assertions.assertThat(users.count()).isEqualTo(users.truncate());
							Assertions.assertThat(auditLog.count()).isEqualTo(auditLog.clear());

							PCLibDBSpringTest.assertPersonQueryMethods(people);
							PCLibDBSpringTest.assertUserAndAuditQueryMethods(users, auditLog);

							Assertions.assertThat(context).hasSingleBean(MoreTypeFactory.class);
							PCLibDBSpringTest
									.assertMoreTypeRegistered(protocol, context.getBean(MoreTypeFactory.class), people, users, auditLog);
						} finally {
							PCLibDBSpringTest.dropAll(context.getBeansOfType(AbstractDBTable.class),
									context.getBeansOfType(Database.class));
						}
					});
		} finally {
			protocol.cleanup();
		}
	}

	private static void assertMoreTypeRegistered(
			final ProtocolConfig config,
			final MoreTypeFactory typeFactory,
			final PersonTable people,
			final UserTable users,
			final AuditLogTable auditLog) {
		if (typeFactory.supports(config.getProtocol())) {
			for (final SQLQueryable<?> sqlQueryable : new SQLQueryable<?>[] { people, users, auditLog }) {
				Assertions.assertThat(sqlQueryable.getDatabaseEntryUtils()
						.getColumnTypeProvider()
						.computeType(Age.class, new DelegatingHintOwner(Collections.emptyMap()))
						.distinct()
						.count()).isGreaterThanOrEqualTo(1);
				Assertions
						.assertThat(sqlQueryable.getDatabaseEntryUtils()
								.getColumnTypeProvider()
								.getTypeFor(Age.class, Optional.empty(), new DelegatingHintOwner(Collections.emptyMap())))
						.isInstanceOf(AgeType.class);
			}
		} else {
			Assertions.assertThat(people.getDatabaseEntryUtils()
					.getColumnTypeProvider()
					.computeType(Age.class, new DelegatingHintOwner(Collections.emptyMap()))
					.distinct()
					.count()).isEqualTo(0);
			Assertions
					.assertThatThrownBy(() -> people.getDatabaseEntryUtils()
							.getColumnTypeProvider()
							.getTypeFor(Age.class, Optional.empty(), new DelegatingHintOwner(Collections.emptyMap())))
					.isInstanceOf(NoMatchingTypeFoundException.class);
		}
	}

}
