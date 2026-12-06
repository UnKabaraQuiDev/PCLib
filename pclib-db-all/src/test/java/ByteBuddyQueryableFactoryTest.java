import java.lang.reflect.Constructor;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import lu.kbra.pclib.db.annotations.entry.Column;
import lu.kbra.pclib.db.annotations.entry.PrimaryKey;
import lu.kbra.pclib.db.annotations.query.Param;
import lu.kbra.pclib.db.annotations.query.Query;
import lu.kbra.pclib.db.base.Database;
import lu.kbra.pclib.db.connector.SQLiteDatabaseConnector;
import lu.kbra.pclib.db.factory.ByteBuddyQueryableFactory;
import lu.kbra.pclib.db.factory.QueryableFactory;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.intercept.QueryMethodProxy;
import lu.kbra.pclib.db.table.AbstractDBTable;
import lu.kbra.pclib.db.table.DatabaseTable;
import lu.kbra.pclib.db.table.ProxyDatabaseTable;
import lu.kbra.pclib.db.utils.BaseProxyDatabaseEntryUtils;
import lu.kbra.pclib.db.utils.impl.ProxyDatabaseEntryUtils;
import lu.kbra.pclib.db.view.DatabaseView;
import lu.kbra.pclib.db.view.ProxyDatabaseView;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

public class ByteBuddyQueryableFactoryTest {

	@TempDir
	Path temp;

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Entry implements DatabaseEntry {
		@Column
		@PrimaryKey
		private int id;
		@Column
		private String name;
	}

	public static abstract class ParentTable extends DatabaseTable<Entry> {
		protected ParentTable(final Database db, final String name) {
			super(db, name);
		}

		@Query(columns = { "name" })
		public abstract Optional<Entry> byName(@Param("name") String name);
	}

	public interface Counts {
		@Query("SELECT COUNT(*) FROM {NAME}")
		int rowCount();
	}

	public static abstract class CountsTable extends ParentTable implements Counts {
		protected CountsTable(final Database db, final String name) {
			super(db, name);
		}

		@Query("SELECT COUNT(*) FROM {NAME}")
		public int concreteQuery() {
			return -1;
		}

		public String ordinaryMethod() {
			return "ordinary";
		}
	}

	public static class PlainTable extends DatabaseTable<Entry> {
		public PlainTable(final Database db) {
			super(db);
		}
	}

	public interface InterfaceTable extends AbstractDBTable<Entry> {
		@Query("SELECT COUNT(*) FROM {NAME}")
		int rowCount();
	}

	public interface NamedInterfaceTable extends ProxyDatabaseTable<Entry> {
		void ctor(Database database, String name);

		@Query("SELECT COUNT(*) FROM {NAME}")
		int rowCount();
	}

	public interface InterfaceView extends ProxyDatabaseView<Entry> {
		@Query("SELECT COUNT(*) FROM {NAME}")
		int rowCount();
	}

	public static class CustomCountsTable extends CountsTable {
		public CustomCountsTable(final Database database, final String name) {
			super(database, name);
		}

		@Override
		public Optional<Entry> byName(final String name) {
			return Optional.empty();
		}

		@Override
		public int rowCount() {
			return 42;
		}
	}

	private static QueryableFactory customFactory(final Integer score) {
		return new QueryableFactory() {
			@Override
			public Integer eval(final Class<? extends SQLQueryable<?>> type) {
				return type == CountsTable.class ? score : EXCLUDE;
			}

			@Override
			public <T extends SQLQueryable<?>> T create(final Class<T> type, final Constructor<?> constructor,
					final Object... args) {
				return type.cast(new CustomCountsTable((Database) args[0], (String) args[1]));
			}
		};
	}

	@Test
	void ranksFactoriesAndUsesDatabaseDelegates() throws Exception {
		final BaseProxyDatabaseEntryUtils utils = new BaseProxyDatabaseEntryUtils("sqlite");
		utils.setProxyEnabled(true);
		final Database db = new Database(new SQLiteDatabaseConnector(this.temp.toUri()), "ranked", utils);
		final QueryableFactory builtin = utils.getQueryableFactory(CountsTable.class);
		Assertions.assertInstanceOf(ByteBuddyQueryableFactory.class, builtin);
		Assertions.assertEquals(1, utils.getQueryableFactoryProvider().getQueryableFactories().size());
		final QueryableFactory excluded = customFactory(null);
		final QueryableFactory lower = customFactory(10);
		final QueryableFactory higher = customFactory(200);
		final QueryableFactory tied = customFactory(200);
		utils.getQueryableFactoryProvider().getQueryableFactories().addAll(Arrays.asList(excluded, lower, higher, tied));
		Assertions.assertEquals(Arrays.asList(higher, tied, builtin, lower),
				utils.getQueryableFactoryProvider().computeFactory(CountsTable.class).collect(Collectors.toList()));
		Assertions.assertSame(higher, utils.getQueryableFactory(CountsTable.class));
		Assertions.assertInstanceOf(CustomCountsTable.class, db.createQueryable(CountsTable.class, db, "custom"));
		final Constructor<?> ctor = CountsTable.class.getDeclaredConstructor(Database.class, String.class);
		Assertions.assertEquals(42, db.createQueryable(CountsTable.class, ctor, db, "explicit").rowCount());
		Assertions.assertSame(builtin, utils.getQueryableFactory(InterfaceTable.class));
		Assertions.assertSame(PlainTable.class, db.createQueryable(PlainTable.class, db).getClass());
		utils.setProxyEnabled(false);
		Assertions.assertThrows(IllegalStateException.class, () -> db.createQueryable(CountsTable.class, db, "disabled"));
		utils.setProxyEnabled(true);
		Assertions.assertSame(higher, utils.getQueryableFactory(CountsTable.class));
	}

	@Test
	void interfaceConstructorDeclarationsRestrictBothCreationOverloads() throws Exception {
		final BaseProxyDatabaseEntryUtils utils = new BaseProxyDatabaseEntryUtils("sqlite");
		utils.setProxyEnabled(true);
		final Database db = new Database(new SQLiteDatabaseConnector(this.temp.toUri()), "constructors", utils);
		final NamedInterfaceTable table = db.createQueryable(NamedInterfaceTable.class, db, "named_items");
		final Constructor<?> named = DatabaseTable.class.getConstructor(Database.class, String.class);
		Assertions.assertNotNull(db.createQueryable(NamedInterfaceTable.class, named, db, "other_items"));
		Assertions.assertThrows(IllegalArgumentException.class, () -> db.createQueryable(NamedInterfaceTable.class, db));
		final Constructor<?> unnamed = DatabaseTable.class.getConstructor(Database.class);
		Assertions.assertThrows(IllegalArgumentException.class, () -> db.createQueryable(NamedInterfaceTable.class, unnamed, db));
		Assertions.assertThrows(UnsupportedOperationException.class, () -> table.ctor(db));
		Assertions.assertThrows(UnsupportedOperationException.class, () -> table.ctor(db, "not_a_constructor_call"));
		final InterfaceView view = db.createQueryable(InterfaceView.class, db);
		Assertions.assertInstanceOf(DatabaseView.class, view);
		Assertions.assertThrows(UnsupportedOperationException.class, () -> view.ctor(db));
		try {
			db.register(table).scanFromBeans().createBeans(null);
			Assertions.assertEquals("named_items", table.getName());
			Assertions.assertEquals(0, table.rowCount());
		} finally {
			if (db.getStructure() != null && db.exists()) {
				db.drop();
			}
		}
	}

	@Test
	void disabledByDefaultAndOrdinaryQueryablesStillWork() {
		final BaseProxyDatabaseEntryUtils utils = new BaseProxyDatabaseEntryUtils("sqlite");
		final Database db = new Database(new SQLiteDatabaseConnector(this.temp.toUri()), "disabled", utils);
		Assertions.assertFalse(utils.isProxyEnabled());
		Assertions.assertThrows(IllegalStateException.class, () -> utils.createQueryable(CountsTable.class, db, "items"));
		Assertions.assertEquals(PlainTable.class, utils.createQueryable(PlainTable.class, db).getClass());
	}

	@Test
	void compilesQueriesAfterScanningAndKeepsInstancesSeparate() {
		final BaseProxyDatabaseEntryUtils utils = new BaseProxyDatabaseEntryUtils("sqlite");
		utils.setProxyEnabled(true);
		final Database db = new Database(new SQLiteDatabaseConnector(this.temp.toUri()), "proxy", utils);
		final CountsTable first = utils.createQueryable(CountsTable.class, db, "first_items");
		final CountsTable second = utils.createQueryable(CountsTable.class, db, "second_items");
		Assertions.assertSame(first.getClass(), second.getClass());
		Assertions.assertTrue(first instanceof QueryMethodProxy);
		Assertions.assertEquals("ordinary", first.ordinaryMethod());
		Assertions.assertThrows(IllegalStateException.class, first::rowCount);
		try {
			db.register(first, second).scanFromBeans();
			db.createBeans(null);
			Assertions.assertSame(CountsTable.class, first.getTargetClass());
			first.insert(new Entry(1, "alpha"));
			second.insert(new Entry(1, "beta"));
			second.insert(new Entry(2, "gamma"));
			Assertions.assertEquals(1, first.rowCount());
			Assertions.assertEquals(2, second.rowCount());
			Assertions.assertEquals(2, second.concreteQuery());
			Assertions.assertEquals("alpha", first.byName("alpha").get().getName());
			Assertions.assertFalse(second.byName("alpha").isPresent());
		} finally {
			if (db.getStructure() != null && db.exists()) {
				db.drop();
			}
		}
	}

	@Test
	void supportsInterfaceRepositories() {
		final BaseProxyDatabaseEntryUtils utils = new BaseProxyDatabaseEntryUtils("sqlite");
		utils.setProxyEnabled(true);
		final Database db = new Database(new SQLiteDatabaseConnector(this.temp.toUri()), "interface_proxy", utils);
		final InterfaceTable table = utils.createQueryable(InterfaceTable.class, db, "interface_items");
		try {
			db.register(table).scanFromBeans().createBeans(null);
			Assertions.assertSame(InterfaceTable.class, table.getTargetClass());
			Assertions.assertEquals(0, table.rowCount());
		} finally {
			if (db.getStructure() != null && db.exists()) {
				db.drop();
			}
		}
	}

	@Test
	void missingByteBuddyFailsOnlyWhenEnabled() throws Exception {
		final String utilsName = BaseProxyDatabaseEntryUtils.class.getName();
		final URL core = BaseProxyDatabaseEntryUtils.class.getProtectionDomain().getCodeSource().getLocation();
		try (URLClassLoader loader = new URLClassLoader(new URL[] { core }, this.getClass().getClassLoader()) {
			@Override
			protected Class<?> loadClass(final String name, final boolean resolve) throws ClassNotFoundException {
				if (name.startsWith("net.bytebuddy.")) {
					throw new ClassNotFoundException(name);
				}
				if (utilsName.equals(name)) {
					synchronized (this.getClassLoadingLock(name)) {
						Class<?> type = this.findLoadedClass(name);
						if (type == null) {
							type = this.findClass(name);
						}
						if (resolve) {
							this.resolveClass(type);
						}
						return type;
					}
				}
				return super.loadClass(name, resolve);
			}
		}) {
			final ProxyDatabaseEntryUtils utils = (ProxyDatabaseEntryUtils) loader.loadClass(utilsName)
					.getConstructor(String.class)
					.newInstance("sqlite");
			Assertions.assertFalse(utils.isProxyEnabled());
			final IllegalStateException failure = Assertions.assertThrows(IllegalStateException.class, () -> utils.setProxyEnabled(true));
			Assertions.assertTrue(failure.getMessage().contains("net.bytebuddy:byte-buddy"));
			Assertions.assertFalse(utils.isProxyEnabled());
			final QueryableFactory custom = customFactory(200);
			utils.getQueryableFactoryProvider().getQueryableFactories().add(custom);
			utils.setProxyEnabled(true);
			Assertions.assertSame(custom, utils.getQueryableFactory(CountsTable.class));
		}
	}

}
