package lu.kbra.pclib.db.migration;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import lu.kbra.pclib.db.annotations.entry.Column;
import lu.kbra.pclib.db.annotations.entry.Nullable;
import lu.kbra.pclib.db.annotations.entry.PrimaryKey;
import lu.kbra.pclib.db.annotations.entry.Unique;
import lu.kbra.pclib.db.annotations.queryable.def.TableId;
import lu.kbra.pclib.db.base.Database;
import lu.kbra.pclib.db.connector.SQLiteDatabaseConnector;
import lu.kbra.pclib.db.domain.table.TableStructure;
import lu.kbra.pclib.db.domain.table.TableStructure.State;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.table.DatabaseTable;
import lu.kbra.pclib.db.utils.BaseProxyDatabaseEntryUtils;

class LazyMigrationTableTest {

	public static class OldData implements DatabaseEntry {
		@Column
		@PrimaryKey
		public Long id;
	}

	public static class NewData extends OldData {
		@Column
		@Nullable
		@Unique
		public String added;
	}

	@TableId("lifecycle")
	public static class OldTable extends DatabaseTable<OldData> {
		public OldTable(Database db) {
			super(db, "old_lifecycle");
		}
	}

	@TableId("lifecycle")
	public static class NewTable extends DatabaseTable<NewData> {
		public NewTable(Database db) {
			super(db, "new_lifecycle");
		}
	}

	public static class Migration implements DatabaseMigration {
		@Autowired
		@Lazy
		private NewTable table;
		int executed;

		@Override
		public String id() {
			return "lazy-lifecycle";
		}

		@Override
		public String name() {
			return id();
		}

		@Override
		public int order() {
			return 0;
		}

		@Override
		public DatabaseMigrationPhase[] phases() {
			return new DatabaseMigrationPhase[] { new ManualMigrationPhase("old", "old metadata", 0, MigrationPhase.REMOVE_CONSTRAINTS) {
				@Override
				public void up(Statement stmt) throws SQLException {
					assertEquals(State.OLD_STATE, table.getStructure().getState());
					assertEquals("old_lifecycle", table.getName());
					assertEquals(1, table.getStructure().getColumns().length);
					stmt.executeQuery(super.resolve("SELECT {M:id} FROM {NAME}", table)).close();
					executed++;
				}
			}, new ManualMigrationPhase("populate", "populate rebuilt column", -1, MigrationPhase.CHANGE_COLUMNS) {
				@Override
				public void up(Statement stmt) throws SQLException {
					stmt.execute(super.resolve("UPDATE {NAME} SET {Q:added} = 'ENONCE'", table));
					executed++;
				}
			}, new ManualMigrationPhase("rebuilt", "rebuilt metadata", 0, MigrationPhase.CHANGE_COLUMNS) {
				@Override
				public void up(Statement stmt) throws SQLException {
					assertEquals("new_lifecycle", table.getName());
					assertTrue(Arrays.stream(table.getStructure().getColumns()).anyMatch(c -> c.getLocalName().equals("added")));
					assertEquals(1, table.count());
					stmt.execute(super.resolve("UPDATE {NAME} SET {Q:added} = REPLACE({M:added}, 'ENONCE', 'STATEMENT')", table));
					try (java.sql.ResultSet rs = stmt.executeQuery(super.resolve("SELECT {M:added} FROM {NAME}", table))) {
						assertTrue(rs.next());
						assertEquals("STATEMENT", rs.getString(1));
					}
					executed++;
				}
			} };
		}
	}

	@Configuration(proxyBeanMethods = false)
	static class Config {
		@Bean
		Database database() throws Exception {
			SQLiteDatabaseConnector connector = new SQLiteDatabaseConnector(Files.createTempDirectory("pclib-lazy").toUri());
			return new Database(connector, "lifecycle", new BaseProxyDatabaseEntryUtils(connector.getProtocol()));
		}

		@Bean
		NewTable table(Database db) {
			return new NewTable(db);
		}

		@Bean
		Migration migration() {
			return new Migration();
		}
	}

	@Test
	void lazyTableUsesOldMetadataAndTracksSqliteRebuild() throws Exception {
		try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Config.class)) {
			Database db = context.getBean(Database.class);
			try {
				OldTable old = new OldTable(db);
				db.register(old).initMigrationSupport(true).scanFromBeans();
				db.migrate(Collections.emptyList(), (t, b) -> {
				}, EnumSet.allOf(MigrationOption.class));
				OldData row = new OldData();
				row.id = 1L;
				old.insert(row);
				NewTable table = context.getBean(NewTable.class);
				db.clearBeans();
				db.setMigrationSupport(null);
				db.register(table).initMigrationSupport(true).scanFromBeans();
				TableStructure structure = table.getStructure();
				Migration migration = context.getBean(Migration.class);
				db.migrate(Collections.singletonList(migration), (t, b) -> {
				}, EnumSet.allOf(MigrationOption.class));
				assertEquals(3, migration.executed);
				assertSame(structure, table.getStructure());
				assertEquals(State.READY, structure.getState());
				assertNull(structure.getMigrationStructure());
			} finally {
				db.drop();
				db.getConnector().reset();
			}
		}
	}
}
