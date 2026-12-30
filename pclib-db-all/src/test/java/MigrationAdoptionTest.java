import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.sql.Statement;
import java.util.Collections;
import java.util.EnumSet;

import org.junit.jupiter.api.Test;

import lu.kbra.pclib.db.annotations.entry.Column;
import lu.kbra.pclib.db.annotations.entry.Nullable;
import lu.kbra.pclib.db.annotations.entry.PrimaryKey;
import lu.kbra.pclib.db.base.Database;
import lu.kbra.pclib.db.connector.SQLiteDatabaseConnector;
import lu.kbra.pclib.db.connector.impl.AbstractConnection;
import lu.kbra.pclib.db.domain.column.ColumnData;
import lu.kbra.pclib.db.domain.table.SQLQueryableStructure;
import lu.kbra.pclib.db.domain.table.TableStructure.State;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.migration.MigrationOption;
import lu.kbra.pclib.db.table.DatabaseTable;
import lu.kbra.pclib.db.utils.BaseProxyDatabaseEntryUtils;
import lu.kbra.pclib.db.utils.DatabaseScanner;

public class MigrationAdoptionTest {

	public static class OldData implements DatabaseEntry {
		@Column
		@PrimaryKey
		public Long id;
	}

	public static class NewData extends OldData {
		@Column
		@Nullable
		public String added;
	}

	public static class OldTable extends DatabaseTable<OldData> {
		public OldTable(Database db) {
			super(db, "adoption");
		}
	}

	public static class NewTable extends DatabaseTable<NewData> {
		public NewTable(Database db) {
			super(db, "adoption");
		}
	}

	@Test
	void attachesStructureBeforeScanningColumns() throws Exception {
		final SQLiteDatabaseConnector connector = new SQLiteDatabaseConnector(Files.createTempDirectory("pclib-scan").toUri());
		final Database db = new Database(connector, "scan_test", new BaseProxyDatabaseEntryUtils(connector.getProtocol()));
		final OldTable table = new OldTable(db);
		final DatabaseScanner scanner = new DatabaseScanner(db) {
			@Override
			public synchronized ColumnData[] computeColumnsFor(
					SQLQueryable<?> queryable,
					SQLQueryableStructure structure,
					Class<? extends DatabaseEntry> entryClass) {
				assertSame(structure, queryable.getStructure());
				assertEquals(State.UNSCANNED, table.getStructure().getState());
				assertNotNull(table.getQualifiedName());
				return super.computeColumnsFor(queryable, structure, entryClass);
			}
		};
		scanner.register(table).doScan();
		assertEquals(State.READY, table.getStructure().getState());
		connector.reset();
	}

	@Test
	void adoptsExistingColumnsAndRepairsStaleSnapshots() throws Exception {
		final SQLiteDatabaseConnector connector = new SQLiteDatabaseConnector(Files.createTempDirectory("pclib-adoption").toUri());
		final Database db = new Database(connector, "adoption_test", new BaseProxyDatabaseEntryUtils(connector.getProtocol()));
		try {
			final OldTable old = new OldTable(db);
			db.register(old).scanFromBeans();
			db.create();
			db.createBeans((t, created) -> {
			});
			try (AbstractConnection c = db.use(); Statement stmt = c.createStatement()) {
				stmt.execute("INSERT INTO " + old.getQualifiedName() + " (id) VALUES (7)");
			}

			final NewTable updated = new NewTable(db);
			final NewData key = new NewData();
			key.id = 7L;
			db.clearBeans().register(updated).initMigrationSupport(true).scanFromBeans();
			db.migrate(Collections.emptyList(), (t, created) -> {
			}, EnumSet.allOf(MigrationOption.class));
			assertEquals(1, updated.count());
			assertNull(updated.load(key).added);

			// Simulate an older INITIAL snapshot which incorrectly claimed this column existed.
			try (AbstractConnection c = db.use(); Statement stmt = c.createStatement()) {
				stmt.execute("ALTER TABLE " + updated.getQualifiedName() + " DROP COLUMN added");
			}
			db.migrate(Collections.emptyList(), (t, created) -> {
			}, EnumSet.noneOf(MigrationOption.class));
			db.migrate(Collections.emptyList(), (t, created) -> {
			}, EnumSet.allOf(MigrationOption.class));
			assertEquals(1, updated.count());
			assertEquals(Long.valueOf(7), updated.load(key).id);
			assertNull(updated.load(key).added);
			db.migrate(Collections.emptyList(), (t, created) -> {
			}, EnumSet.allOf(MigrationOption.class));
			assertEquals(1, updated.count());
		} finally {
			db.drop();
			connector.reset();
		}
	}
}
