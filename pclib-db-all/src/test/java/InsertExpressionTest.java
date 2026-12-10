import java.lang.reflect.AnnotatedType;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import lu.kbra.pclib.db.annotations.entry.AutoIncrement;
import lu.kbra.pclib.db.annotations.entry.Column;
import lu.kbra.pclib.db.annotations.entry.DefaultValue;
import lu.kbra.pclib.db.annotations.entry.InsertExpression;
import lu.kbra.pclib.db.annotations.entry.PrimaryKey;
import lu.kbra.pclib.db.annotations.entry.UpdateExpression;
import lu.kbra.pclib.db.autobuild.sqlite.column.text.StringColumnType;
import lu.kbra.pclib.db.base.Database;
import lu.kbra.pclib.db.connector.SQLiteDatabaseConnector;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.impl.HintsOwner;
import lu.kbra.pclib.db.table.DatabaseTable;
import lu.kbra.pclib.db.utils.impl.EncodingTypeProvider;
import lu.kbra.pclib.db.utils.registry.ColumnTypeFactory;

import lombok.Data;

public class InsertExpressionTest {

	@TempDir
	Path temp;

	@Data
	public static class Entry implements DatabaseEntry {
		@Column
		@PrimaryKey
		@AutoIncrement
		private int id;
		@Column
		@InsertExpression("UPPER(?)")
		private String name;
		@Column
		@InsertExpression(value = "ABS(-42)", current = false)
		@UpdateExpression("ABS(-43)")
		@DefaultValue("1")
		private Integer number;
		@Column
		@DefaultValue("'fallback'")
		private String note;
		@Column
		@DefaultValue("'unused'")
		@InsertExpression("COALESCE(?, 'expression')")
		private String label;
		@Column
		@InsertExpression(value = "UPPER(?)", dbms = "postgresql")
		private String tag;
	}

	public static class EntryTable extends DatabaseTable<Entry> {
		public EntryTable(final Database database) {
			super(database, "entries");
		}
	}

	@Test
	void insertExpressionsBindOnlyTheirOwnValuesInSingleAndBatchInserts() {
		final Database db = new Database(new SQLiteDatabaseConnector(this.temp.toUri()), "insert_expressions");
		final EntryTable table = new EntryTable(db);
		try {
			db.register(table).scanFromBeans();
			db.createBeans(null);

			final Entry single = newEntry(null);
			single.setNumber(99);
			final Entry inserted = table.insertAndReload(single);
			Assertions.assertEquals("ALICE", inserted.getName());
			Assertions.assertEquals(Integer.valueOf(42), inserted.getNumber());
			Assertions.assertEquals("fallback", inserted.getNote());
			Assertions.assertEquals("expression", inserted.getLabel());
			Assertions.assertEquals("mixedCase", inserted.getTag());

			final Entry first = newEntry("custom");
			final Entry second = newEntry(null);
			final Entry third = newEntry("another");
			table.insertAndReloadAll(Arrays.asList(first, second, third));
			Assertions.assertEquals("custom", first.getNote());
			Assertions.assertEquals("fallback", second.getNote());
			Assertions.assertEquals("another", third.getNote());
			Assertions.assertEquals("ALICE", third.getName());
			Assertions.assertEquals(Integer.valueOf(42), second.getNumber());

			inserted.setName("Bob");
			inserted.setNumber(100);
			final Entry updated = table.updateAndReload(inserted);
			Assertions.assertEquals("Bob", updated.getName());
			Assertions.assertEquals(Integer.valueOf(43), updated.getNumber());
		} finally {
			if (db.getStructure() != null && db.exists()) {
				db.drop();
			}
		}
	}

	private Entry newEntry(final String note) {
		final Entry entry = new Entry();
		entry.setName("alice");
		entry.setTag("mixedCase");
		entry.setNote(note);
		return entry;
	}

	@Data
	public static class MultiParameterEntry implements DatabaseEntry {
		@Column
		@PrimaryKey
		@AutoIncrement
		private int id;
		@Column
		@InsertExpression("? || ?")
		@UpdateExpression(value = "? || ?", current = true)
		private String name;
		@Column
		private int number;
	}

	public static class MultiParameterTable extends DatabaseTable<MultiParameterEntry> {
		public MultiParameterTable(final Database database) {
			super(database, "multi_parameter_entries");
		}
	}

	@Test
	void insertAndUpdateAdvanceByTheColumnTypesParameterCount() {
		final Database db = new Database(new SQLiteDatabaseConnector(this.temp.toUri()), "multi_parameter");
		db.getDatabaseEntryUtils().getColumnTypeProvider().getColumnTypeFactories().add(new ColumnTypeFactory<DoubleBindingStringType>() {
			@Override
			public Integer eval(final Class<?> type, final HintsOwner hints, final EncodingTypeProvider encodings) {
				return type == String.class ? 100 : null;
			}

			@Override
			public DoubleBindingStringType
					get(final Optional<AnnotatedType> type, final HintsOwner hints, final EncodingTypeProvider encodings) {
				return new DoubleBindingStringType();
			}

			@Override
			public Class<DoubleBindingStringType> getCreatedType() {
				return DoubleBindingStringType.class;
			}
		});
		final MultiParameterTable table = new MultiParameterTable(db);
		try {
			db.register(table).scanFromBeans();
			db.createBeans(null);
			final MultiParameterEntry entry = new MultiParameterEntry();
			entry.setName("ab");
			entry.setNumber(7);
			final MultiParameterEntry inserted = table.insertAndReload(entry);
			Assertions.assertEquals("abab", inserted.getName());
			Assertions.assertEquals(7, inserted.getNumber());

			inserted.setName("cd");
			inserted.setNumber(8);
			final MultiParameterEntry updated = table.updateAndReload(inserted);
			Assertions.assertEquals("cdcd", updated.getName());
			Assertions.assertEquals(8, updated.getNumber());
		} finally {
			if (db.getStructure() != null && db.exists()) {
				db.drop();
			}
		}
	}

	private static class DoubleBindingStringType extends StringColumnType {
		@Override
		public void store(final PreparedStatement statement, final int index, final String value) throws SQLException {
			super.store(statement, index, value);
			super.store(statement, index + 1, value);
		}

		@Override
		public int storeLength(final int index, final String value) {
			return 2;
		}
	}
}
