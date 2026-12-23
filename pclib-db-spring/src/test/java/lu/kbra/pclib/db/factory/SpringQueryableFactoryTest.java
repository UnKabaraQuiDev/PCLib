package lu.kbra.pclib.db.factory;

import java.lang.reflect.Constructor;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.QualifierAnnotationAutowireCandidateResolver;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

import lu.kbra.pclib.db.annotations.query.Query;
import lu.kbra.pclib.db.base.AuditLogData;
import lu.kbra.pclib.db.base.Database;
import lu.kbra.pclib.db.base.DeferredDatabase;
import lu.kbra.pclib.db.connector.SQLiteDatabaseConnector;
import lu.kbra.pclib.db.dbms.SQLiteDbmsProvider;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.intercept.SharedQueryMethodInterceptor;
import lu.kbra.pclib.db.table.DeferredDatabaseTable;
import lu.kbra.pclib.db.table.ProxyDatabaseTable;
import lu.kbra.pclib.db.utils.SpringDatabaseEntryUtils;

class SpringQueryableFactoryTest {

	public abstract static class AuditLogTable extends DeferredDatabaseTable<AuditLogData> {

		public AuditLogTable(final DeferredDatabase database) {
			super(database);
		}

		@Query("SELECT COUNT(*) FROM {NAME}")
		public abstract int rowCount();

	}

	public interface CoreConstructorTable extends ProxyDatabaseTable<AuditLogData> {
		@Override
		void ctor(@Qualifier("audit") Database database);

		@Query("SELECT COUNT(*) FROM {NAME}")
		int rowCount();
	}

	public interface LegacyConstructorTable extends ProxyDatabaseTable<AuditLogData> {
		void ctor(@Qualifier("audit") DeferredDatabase database);

		@Query("SELECT COUNT(*) FROM {NAME}")
		int rowCount();
	}

	@Test
	void interfaceFactoryBeansHonorQualifiersAndSelectHighestScoringFactory(@TempDir final Path directory) throws Exception {
		final SQLiteDbmsProvider provider = new SQLiteDbmsProvider();
		final SharedQueryMethodInterceptor interceptor = new SharedQueryMethodInterceptor();
		final SpringDatabaseEntryUtils utils = new SpringDatabaseEntryUtils(provider.getProtocol(),
				provider.createStructureVisitor(),
				provider.createFunctionResolver(),
				interceptor);
		final DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
		beans.setAutowireCandidateResolver(new QualifierAnnotationAutowireCandidateResolver());
		final DeferredDatabase database = new DeferredDatabase(new SQLiteDatabaseConnector(directory.toUri()), "audit", utils, beans);
		final DeferredDatabase other = new DeferredDatabase(new SQLiteDatabaseConnector(directory.toUri()), "other", utils, beans);
		beans.registerSingleton("audit", database);
		beans.registerSingleton("other", other);
		Assertions.assertEquals(1, utils.getQueryableFactoryProvider().getQueryableFactories().size());
		final AtomicInteger calls = new AtomicInteger();
		final SpringQueryableFactory custom = new SpringQueryableFactory(interceptor) {
			@Override
			public Integer eval(final Class<? extends SQLQueryable<?>> type) {
				return type == CoreConstructorTable.class ? PERFECT_MATCH_SCORE : EXCLUDE;
			}

			@Override
			public <T extends SQLQueryable<?>> T create(final Class<T> type, final Constructor<?> constructor, final Object... args) {
				calls.incrementAndGet();
				return super.create(type, constructor, args);
			}
		};
		utils.getQueryableFactoryProvider().getQueryableFactories().add(custom);
		final CoreConstructorTable core = new AbstractSQLQueryableFactoryBean<>(CoreConstructorTable.class, beans).getObject();
		final LegacyConstructorTable legacy = new AbstractSQLQueryableFactoryBean<>(LegacyConstructorTable.class, beans).getObject();
		Assertions.assertSame(database, core.getDatabase());
		Assertions.assertSame(database, legacy.getDatabase());
		Assertions.assertSame(custom, utils.getQueryableFactory(CoreConstructorTable.class));
		Assertions.assertNotSame(custom, utils.getQueryableFactory(LegacyConstructorTable.class));
		Assertions.assertEquals(1, calls.get());
		Assertions.assertThrows(UnsupportedOperationException.class, () -> core.ctor(database));
		Assertions.assertThrows(UnsupportedOperationException.class, () -> legacy.ctor(database));
		Assertions.assertThrows(UnsupportedOperationException.class, () -> legacy.ctor((Database) database));
		try {
			database.register(core, legacy).scanFromBeans().createBeans(null);
			Assertions.assertEquals(0, core.rowCount());
			Assertions.assertEquals(0, legacy.rowCount());
		} finally {
			if (database.getStructure() != null && database.exists()) {
				database.drop();
			}
		}
	}

	@Test
	void factoryBeanUsesDatabaseEntryUtilsAndScanBuildsQueries(@TempDir final Path directory) throws Exception {
		final SQLiteDbmsProvider provider = new SQLiteDbmsProvider();
		final SharedQueryMethodInterceptor interceptor = new SharedQueryMethodInterceptor();
		final SpringDatabaseEntryUtils utils = new SpringDatabaseEntryUtils(provider.getProtocol(),
				provider.createStructureVisitor(),
				provider.createFunctionResolver(),
				interceptor);
		final DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
		final DeferredDatabase database = new DeferredDatabase(new SQLiteDatabaseConnector(directory.toUri()),
				"spring_factory",
				utils,
				beans);
		beans.registerSingleton("database", database);

		Assertions.assertTrue(utils.isProxyEnabled());
		Assertions.assertInstanceOf(SpringQueryableFactory.class, utils.getQueryableFactory(AuditLogTable.class));
		final AuditLogTable direct = utils.createQueryable(AuditLogTable.class, database);
		final AuditLogTable bean = new DeferredSQLQueryableFactoryBean<>(AuditLogTable.class, beans).getObject();
		Assertions.assertSame(interceptor, direct.getInterceptor());
		Assertions.assertSame(interceptor, bean.getInterceptor());
		try {
			database.register(bean).scanFromBeans().createBeans(null);
			bean.insert(new AuditLogData("event"));
			Assertions.assertEquals(1, bean.rowCount());
		} finally {
			if (database.getStructure() != null && database.exists()) {
				database.drop();
			}
		}
	}

}
