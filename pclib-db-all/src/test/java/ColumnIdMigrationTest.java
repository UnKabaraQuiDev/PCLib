import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.sql.Statement;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import lu.kbra.pclib.db.annotations.entry.Column;
import lu.kbra.pclib.db.annotations.entry.ColumnHint;
import lu.kbra.pclib.db.annotations.entry.ColumnId;
import lu.kbra.pclib.db.annotations.entry.Nullable;
import lu.kbra.pclib.db.annotations.entry.PrimaryKey;
import lu.kbra.pclib.db.base.Database;
import lu.kbra.pclib.db.connector.SQLiteDatabaseConnector;
import lu.kbra.pclib.db.connector.impl.AbstractConnection;
import lu.kbra.pclib.db.domain.column.ColumnData;
import lu.kbra.pclib.db.domain.column.meta.DefaultColumnHints;
import lu.kbra.pclib.db.domain.table.StructureName;
import lu.kbra.pclib.db.domain.table.TableStructure;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.migration.MigrationColumnType;
import lu.kbra.pclib.db.migration.MigrationOption;
import lu.kbra.pclib.db.migration.compare.ColumnAdded;
import lu.kbra.pclib.db.migration.compare.ColumnRemoved;
import lu.kbra.pclib.db.migration.compare.ColumnRenamed;
import lu.kbra.pclib.db.migration.compare.SchemaChange;
import lu.kbra.pclib.db.migration.compare.StructureComparator;
import lu.kbra.pclib.db.table.DatabaseTable;
import lu.kbra.pclib.db.utils.BaseProxyDatabaseEntryUtils;

class ColumnIdMigrationTest {

	private ColumnData column(String name, String id, String type) {
		Map<String, Object> hints = new HashMap<>();
		if (id != null)
			hints.put(DefaultColumnHints.COLUMN_ID, id);
		return new ColumnData(name, name, null, Collections.emptyMap(), new MigrationColumnType(type), null, hints);
	}

	private TableStructure table(ColumnData... columns) {
		TableStructure table = new TableStructure(new StructureName("example", new String[] { "example" }, "example"),
				OldTable.class,
				OldData.class,
				Collections.emptyMap());
		table.setColumns(columns);
		return table;
	}

	@Test
	void matchesIdsInsteadOfGuessingByType() {
		ColumnData old = column("old_name", "retained", "TEXT");
		ColumnData unrelated = column("unrelated", "added", "TEXT");
		ColumnData renamed = column("new_name", "retained", "INTEGER");
		List<SchemaChange> changes = StructureComparator.compare(table(old), table(unrelated, renamed)).getChanges();
		assertEquals(2, changes.size());
		ColumnRenamed rename = (ColumnRenamed) changes.get(0);
		assertSame(old, rename.getOldColumn());
		assertSame(renamed, rename.getNewColumn());
		assertInstanceOf(ColumnAdded.class, changes.get(1));
	}

	@Test
	void unlabelledOrDifferentIdsAreAddAndRemove() {
		for (String id : new String[] { null, "different" }) {
			List<SchemaChange> changes = StructureComparator
					.compare(table(column("before", id, "TEXT")), table(column("after", "new", "TEXT")))
					.getChanges();
			assertEquals(2, changes.size());
			assertInstanceOf(ColumnRemoved.class, changes.get(0));
			assertInstanceOf(ColumnAdded.class, changes.get(1));
		}
	}

	@Test
	void adoptsIdsByNameAndRejectsDuplicateOrBlankIds() {
		assertTrue(StructureComparator.compare(table(column("name", null, "TEXT")), table(column("name", "stable", "TEXT"))).isEmpty());
		assertThrows(IllegalArgumentException.class,
				() -> StructureComparator.compare(table(), table(column("one", "same", "TEXT"), column("two", "same", "TEXT"))));
		assertThrows(IllegalArgumentException.class, () -> StructureComparator.compare(table(), table(column("one", " ", "TEXT"))));
	}

	public static class OldData implements DatabaseEntry {
		@Column
		@PrimaryKey
		public Long id;
		@Column
		@Nullable
		@ColumnId("stable-value")
		public String before;
	}

	public static class NewData implements DatabaseEntry {
		@Column
		@PrimaryKey
		public Long id;
		@Column
		@Nullable
		@ColumnHint(type = DefaultColumnHints.COLUMN_ID, value = "stable-value")
		public String after;
	}

	public static class FinalData implements DatabaseEntry {
		@Column
		@PrimaryKey
		public Long id;
		@Column
		@Nullable
		@ColumnId("stable-value")
		public String last;
	}

	public static class OldTable extends DatabaseTable<OldData> {
		public OldTable(Database db) {
			super(db, "identities");
		}
	}

	public static class NewTable extends DatabaseTable<NewData> {
		public NewTable(Database db) {
			super(db, "identities");
		}
	}

	public static class FinalTable extends DatabaseTable<FinalData> {
		public FinalTable(Database db) {
			super(db, "identities");
		}
	}

	private void migrate(Database db) {
		db.migrate(Collections.emptyList(), (t, created) -> {
		}, EnumSet.allOf(MigrationOption.class));
	}

	@Test
	void persistsIdsAcrossSuccessiveRenamesAndUpgradesLegacyStorage() throws Exception {
		SQLiteDatabaseConnector connector = new SQLiteDatabaseConnector(Files.createTempDirectory("pclib-column-id").toUri());
		Database db = new Database(connector, "column_id_test", new BaseProxyDatabaseEntryUtils(connector.getProtocol()));
		try {
			OldTable old = new OldTable(db);
			db.register(old).initMigrationSupport(true).scanFromBeans();
			assertEquals("stable-value", old.getStructure().getColumns()[1].getColumnId());
			migrate(db);
			try (AbstractConnection c = db.use(); Statement stmt = c.createStatement()) {
				stmt.execute("INSERT INTO " + old.getQualifiedName() + " (id, before) VALUES (7, 'retained')");
				// Simulate storage and snapshots written before column identities existed.
				stmt.execute(
						"ALTER TABLE " + db.getMigrationSupport().getMigrationColumnTable().getQualifiedName() + " DROP COLUMN column_id");
			}
			migrate(db); // Upgrade storage and adopt IDs by the unchanged SQL name.
			NewTable renamed = new NewTable(db);
			db.clearBeans().register(renamed).initMigrationSupport(true).scanFromBeans();
			migrate(db);
			NewData key = new NewData();
			key.id = 7L;
			assertEquals("retained", renamed.load(key).after);

			FinalTable last = new FinalTable(db);
			db.clearBeans().register(last).initMigrationSupport(true).scanFromBeans();
			migrate(db);
			FinalData finalKey = new FinalData();
			finalKey.id = 7L;
			assertEquals("retained", last.load(finalKey).last);
			migrate(db);
			assertEquals("retained", last.load(finalKey).last);
		} finally {
			db.drop();
			connector.reset();
		}
	}
}
