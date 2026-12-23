import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import lu.kbra.pclib.db.annotations.entry.AutoIncrement;
import lu.kbra.pclib.db.annotations.entry.Check;
import lu.kbra.pclib.db.annotations.entry.Column;
import lu.kbra.pclib.db.annotations.entry.PrimaryKey;
import lu.kbra.pclib.db.annotations.queryable.def.Create;
import lu.kbra.pclib.db.base.Database;
import lu.kbra.pclib.db.connector.PostgreSQLDatabaseConnector;
import lu.kbra.pclib.db.connector.SQLiteDatabaseConnector;
import lu.kbra.pclib.db.domain.column.meta.DefaultColumnHints;
import lu.kbra.pclib.db.domain.table.meta.DefaultQueryableHints;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.migration.MigrationPhase;
import lu.kbra.pclib.db.migration.compare.SchemaDelta;
import lu.kbra.pclib.db.migration.compare.TableAdded;
import lu.kbra.pclib.db.table.DatabaseTable;
import lu.kbra.pclib.db.utils.HintScanner;

import lombok.Data;
import lombok.NoArgsConstructor;

public class CreateAnnotationTest {

	@TempDir
	Path temp;

	@Data
	@NoArgsConstructor
	public static class Entry implements DatabaseEntry {
		@Column
		@PrimaryKey
		@AutoIncrement
		private int id;
		@Column
		private String name;
	}

	@Create(
			value = "CREATE TABLE create_audit (value INTEGER NOT NULL);",
			after = "INSERT INTO {NAME} (name) VALUES ('seed');",
			dbms = "sqlite"
	)
	@Create(after = "INSERT INTO create_audit VALUES (1);", dbms = "sqlite")
	@Create(value = "CREATE TABLE create_extra (id INTEGER);", dbms = "sqlite")
	@Create(value = "CREATE SEQUENCE my_counter START 1;", dbms = "postgresql")
	public static class AnnotatedTable extends DatabaseTable<Entry> {
		public AnnotatedTable(final Database database) {
			super(database, "annotated_items");
		}
	}

	@Check(name = "first", value = "x > 0")
	@Check(name = "second", value = "x < 100")
	private int checked;

	@Test
	void annotationsAreOrdinaryQueryableHints() {
		final Map<String, Object> sqlite = new HintScanner("sqlite").computeQueryableHints(AnnotatedTable.class);
		final List<Map<String, Object>> creates = groups(sqlite, DefaultQueryableHints.CREATE);
		Assertions.assertEquals(3, creates.size());
		Assertions.assertArrayEquals(new String[] { "CREATE TABLE create_audit (value INTEGER NOT NULL);" },
				(String[]) creates.get(0).get(DefaultQueryableHints.CREATE_BEFORE));
		Assertions.assertArrayEquals(new String[] { "INSERT INTO {NAME} (name) VALUES ('seed');" },
				(String[]) creates.get(0).get(DefaultQueryableHints.CREATE_AFTER));
		Assertions.assertFalse(creates.get(1).containsKey(DefaultQueryableHints.CREATE_BEFORE));
		Assertions.assertArrayEquals(new String[] { "INSERT INTO create_audit VALUES (1);" },
				(String[]) creates.get(1).get(DefaultQueryableHints.CREATE_AFTER));
		Assertions.assertArrayEquals(new String[] { "CREATE TABLE create_extra (id INTEGER);" },
				(String[]) creates.get(2).get(DefaultQueryableHints.CREATE_BEFORE));
		Assertions.assertFalse(creates.get(2).containsKey(DefaultQueryableHints.CREATE_AFTER));
		final Map<String, Object> postgres = new HintScanner("postgresql").computeQueryableHints(AnnotatedTable.class);
		Assertions.assertEquals(1, groups(postgres, DefaultQueryableHints.CREATE).size());
		Assertions.assertArrayEquals(new String[] { "CREATE SEQUENCE my_counter START 1;" },
				(String[]) groups(postgres, DefaultQueryableHints.CREATE).get(0).get(DefaultQueryableHints.CREATE_BEFORE));
	}

	@SuppressWarnings("unchecked")
	private static List<Map<String, Object>> groups(final Map<String, Object> hints, final String key) {
		return (List<Map<String, Object>>) hints.get(key);
	}

	@Test
	void existingRepeatedGroupedColumnHintsRemainSeparate() throws NoSuchFieldException {
		final Map<String, Object> hints = new HintScanner("sqlite").computeColumnHints(getClass().getDeclaredField("checked"));
		final List<Map<String, Object>> checks = groups(hints, DefaultColumnHints.CHECK);
		Assertions.assertEquals(2, checks.size());
		Assertions.assertEquals("first", checks.get(0).get(DefaultColumnHints.CHECK_NAME));
		Assertions.assertEquals("x > 0", checks.get(0).get(DefaultColumnHints.CHECK_VALUE));
		Assertions.assertEquals("second", checks.get(1).get(DefaultColumnHints.CHECK_NAME));
		Assertions.assertEquals("x < 100", checks.get(1).get(DefaultColumnHints.CHECK_VALUE));
	}

	@Test
	void executesCreationSqlOnce() {
		final Database db = new Database(new SQLiteDatabaseConnector(this.temp.toUri()), "queryable_hints");
		final AnnotatedTable table = new AnnotatedTable(db);
		try {
			db.register(table).scanFromBeans();
			final String[] sql = table.getCreateSQL();
			Assertions.assertEquals(5, sql.length);
			Assertions.assertEquals("CREATE TABLE create_audit (value INTEGER NOT NULL);", sql[0]);
			Assertions.assertEquals("CREATE TABLE create_extra (id INTEGER);", sql[1]);
			Assertions.assertTrue(sql[2].startsWith("CREATE TABLE "));
			Assertions.assertEquals("INSERT INTO " + table.getQualifiedName() + " (name) VALUES ('seed');", sql[3]);
			Assertions.assertEquals("INSERT INTO create_audit VALUES (1);", sql[4]);

			final SchemaDelta delta = new SchemaDelta(null,
					db.getStructure(),
					Collections.singletonList(new TableAdded(table.getStructure())));
			Assertions.assertEquals(Arrays.asList(sql),
					db.getDatabaseEntryUtils().getStructureVisitor().migrate(delta).get(MigrationPhase.ADD_TABLE));

			db.createBeans(null);
			Assertions.assertFalse(table.create());
			Assertions.assertEquals(1, table.count());
		} finally {
			if (db.getStructure() != null && db.exists()) {
				db.drop();
			}
		}
	}

	@Test
	void postgresSequenceIsCreatedAfterSchemaButBeforeTable() {
		final Database db = new Database(new PostgreSQLDatabaseConnector("user", "password", "localhost", 5432), "queryable_hints");
		final AnnotatedTable table = new AnnotatedTable(db);
		db.register(table).scanFromBeans();
		final String[] sql = table.getCreateSQL();
		Assertions.assertTrue(sql[0].startsWith("CREATE SCHEMA IF NOT EXISTS "));
		Assertions.assertEquals("CREATE SEQUENCE my_counter START 1;", sql[1]);
		Assertions.assertTrue(sql[2].startsWith("CREATE TABLE "));
	}

}
