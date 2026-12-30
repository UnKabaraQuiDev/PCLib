package lu.kbra.pclib.db.utils.impl;

import java.lang.reflect.AnnotatedType;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

import lu.kbra.pclib.PCUtils;
import lu.kbra.pclib.datastructure.tuple.Pair;
import lu.kbra.pclib.datastructure.tuple.ReadOnlyPair;
import lu.kbra.pclib.db.annotations.entry.Column;
import lu.kbra.pclib.db.dbms.registry.ColumnTypeRegistry;
import lu.kbra.pclib.db.dbms.registry.EncodingTypeRegistry;
import lu.kbra.pclib.db.domain.column.ColumnData;
import lu.kbra.pclib.db.domain.column.type.ColumnType;
import lu.kbra.pclib.db.domain.dialect.SQLFunctionResolver;
import lu.kbra.pclib.db.domain.dialect.SQLStructureVisitor;
import lu.kbra.pclib.db.domain.table.SQLQueryableStructure;
import lu.kbra.pclib.db.exception.NoNameException;
import lu.kbra.pclib.db.factory.QueryableFactory;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.table.AbstractDBTable;
import lu.kbra.pclib.db.utils.DatabaseScanner;
import lu.kbra.pclib.db.utils.DelegatingHintOwner;
import lu.kbra.pclib.db.utils.HintScanner;
import lu.kbra.pclib.db.utils.SQLQueryableHookManager;
import lu.kbra.pclib.db.utils.impl.EntryInstanceProvider.FactoryMethod;

public interface DatabaseEntryUtils extends DatabaseEntryUtilsOptionsOwner {

	String TABLE_NAME_KEY = "NAME";
	String FIELD_NAME_KEY = "FIELD";
	String QUALIFIER_KEY = "Q:";
	String FUNCTION_KEY = "F:";
	String TABLE_KEY = "T:";
	String ALIAS_KEY = "A:";
	String PARAMETER_COLUMN_KEY = "P:";
	String PARAMETER_VALUE_KEY = "V:";
	String PROPERTY_KEY = "E:";
	String PROPERTY_ENVIRONMENT_KEY = "E.env:";
	String PROPERTY_SYSTEM_KEY = "E.prop:";
	String PROPERTY_QUERYABLE_KEY = "E.queryable:";
	String PROPERTY_DATABASE_KEY = "E.db:";
	/**
	 * for fields {M:...} or {M:...:...}
	 */
	String MEMBER_KEY = "M:";

	String DBMS_FILTER_ALL = "";

	Set<?> EMPTY_SET = Collections.EMPTY_SET;
	Object[] EMPTY_ARRAY = new Object[0];
	Optional<?> EMPTY_OPTIONAL = Optional.empty();
	Map<?, ?> EMPTY_MAP = Collections.EMPTY_MAP;

	default String fieldToColumnName(final Field field) {
		Objects.requireNonNull(field, "field is null.");
		if (!field.isAnnotationPresent(Column.class)) {
			throw new IllegalArgumentException("Field " + field.getName() + " is not annotated with @Column");
		}
		final Column colAnno = field.getAnnotation(Column.class);
		return colAnno.name().isEmpty() ? this.fieldToColumnName(field.getName()) : colAnno.name();
	}

	default String fieldToColumnName(final String name) {
		Objects.requireNonNull(name, "name is null.");
		return this.getStructureVisitor().memberToColumnName(name);
	}

	/**
	 * Only reload generated keys
	 */
	<T extends DatabaseEntry> void fillInsert(AbstractDBTable<? extends T> table, T data, ResultSet rs) throws SQLException;

	/**
	 * Full reload
	 */
	<T extends DatabaseEntry> void fillLoad(SQLQueryable<? extends T> table, T data, ResultSet rs) throws SQLException;

	/**
	 * Doesn't actually fill but just calls the update method
	 */
	<T extends DatabaseEntry> void fillUpdate(SQLQueryable<? extends T> table, T data) throws SQLException;

	<T extends DatabaseEntry> T fillLoad(final Class<T> entryClazz, final ResultSet rs, final FactoryMethod factoryMethod)
			throws SQLException;

	<T extends DatabaseEntry> void
			fillLoadAll(SQLQueryable<? extends T> table, Class<T> entryClazz, ResultSet result, Consumer<T> listExporter)
					throws SQLException;

	default <T extends DatabaseEntry> ColumnData getColumnFor(final SQLQueryable<? extends T> table, final String name) {
		return this.getColumnFor(table.getStructure(), name);
	}

	ColumnData getColumnFor(SQLQueryableStructure structure, String name);

	ColumnTypeProvider getColumnTypeProvider();

	default EncodingTypeProvider getEncodingTypeProvider() {
		return this.getColumnTypeProvider().getEncodingTypeProvider();
	}

	String getDbmsQualifierName();

	EntryInstanceProvider getEntryInstanceProvider();

	SQLFunctionResolver getFunctionResolver();

	@Deprecated
	<T extends DatabaseEntry> String[] getInsertGeneratedColumnNames(AbstractDBTable<? extends T> table);

	@Deprecated
	<T extends DatabaseEntry> ColumnData[] getInsertGeneratedColumns(AbstractDBTable<? extends T> table);

	HintScanner getHintScanner();

	<T extends DatabaseEntry> Method getInsertMethod(Class<T> data);

	<T extends DatabaseEntry> Method getLoadMethod(Class<T> data);

	/**
	 * returns the names of the columns that aren't null. ignored primary keys, generated and OnUpdate
	 * columns.
	 */
	<T extends DatabaseEntry> String[] getNonNullKeys(SQLQueryable<? extends T> instance, T data);

	<T extends DatabaseEntry> Map<String, Object> getNonNullValues(SQLQueryable<? extends T> instance, T data);

	<T extends DatabaseEntry> String getPreparedDeleteSQL(AbstractDBTable<? extends T> table);

	/*
	 * data entry
	 */
	<T extends DatabaseEntry> String getPreparedInsertSQL(AbstractDBTable<? extends T> table, T data);

	<T extends DatabaseEntry> String getPreparedSelectCountNotNullSQL(SQLQueryable<? extends T> instance, String[] notNullKeys);

	<T extends DatabaseEntry> String
			getPreparedSelectCountUniqueSQL(SQLQueryable<? extends T> instance, String[][] uniqueKeys, boolean[][] isNull);

	<T extends DatabaseEntry> String getPreparedSelectSQL(SQLQueryable<? extends T> table);

	<T extends DatabaseEntry> String
			getPreparedSelectUniqueSQL(SQLQueryable<? extends T> instance, String[][] uniqueKeys, boolean[][] nullable);

	<T extends DatabaseEntry> String getPreparedUpdateSQL(AbstractDBTable<? extends T> table);

	default String[] getPrimaryKeyNames(final SQLQueryableStructure structure) {
		return Arrays.stream(structure.getColumns()).filter(ColumnData::isPrimaryKey).map(ColumnData::getLocalName).toArray(String[]::new);
	}

	default <T extends DatabaseEntry> String[] getPrimaryKeyNames(final SQLQueryable<? extends T> table) {
		return this.getPrimaryKeyNames(table.getStructure());
	}

	default ColumnData[] getPrimaryKeys(final SQLQueryableStructure structure) {
		return Arrays.stream(structure.getColumns()).filter(ColumnData::isPrimaryKey).toArray(ColumnData[]::new);
	}

	default <T extends DatabaseEntry> ColumnData[] getPrimaryKeys(final SQLQueryable<? extends T> table) {
		return this.getPrimaryKeys(table.getStructure());
	}

	default String[] getForeignKeyNames(final SQLQueryableStructure structure) {
		return Arrays.stream(structure.getColumns()).filter(ColumnData::isForeignKey).map(ColumnData::getLocalName).toArray(String[]::new);
	}

	default <T extends DatabaseEntry> String[] getForeignKeyNames(final SQLQueryable<? extends T> table) {
		return this.getForeignKeyNames(table.getStructure());
	}

	default ColumnData[] getForeignKeys(final SQLQueryableStructure structure) {
		return Arrays.stream(structure.getColumns()).filter(ColumnData::isForeignKey).toArray(ColumnData[]::new);
	}

	default <T extends DatabaseEntry> ColumnData[] getForeignKeys(final SQLQueryable<? extends T> table) {
		return this.getForeignKeys(table.getStructure());
	}

	SQLStructureVisitor getStructureVisitor();

	<T extends DatabaseEntry> String getTruncateSQL(AbstractDBTable<? extends T> queryable);

	default ColumnType<?, ?> getTypeFor(final AnnotatedType parameter) {
		return this.getColumnTypeProvider()
				.getTypeFor(parameter, new DelegatingHintOwner(this.getHintScanner().computeTypeHints(parameter)));
	}

	<T extends DatabaseEntry> ReadOnlyPair<String[][], boolean[][]> getUniqueKeys(SQLQueryable<? extends T> table, T data);

	/** @param groupIds annotation group IDs to include; empty includes every unique group. */
	<T extends DatabaseEntry> ReadOnlyPair<String[][], boolean[][]> getUniqueKeys(SQLQueryable<? extends T> table, T data, int... groupIds);

	<T extends DatabaseEntry> Map<String, Pair<Object, Boolean>>[] getUniqueValues(SQLQueryable<? extends T> table, T data);

	/** @param groupIds annotation group IDs to include; empty includes every unique group. */
	<T extends DatabaseEntry> Map<String, Pair<Object, Boolean>>[]
			getUniqueValues(SQLQueryable<? extends T> table, T data, int... groupIds);

	<T extends DatabaseEntry> String[] getUpdateColumnsNames(AbstractDBTable<? extends T> table);

	default boolean matchesDbmsQualifier(final String dbms) {
		final String trimmed = dbms.trim();
		if (trimmed.isEmpty()) {
			return true;
		}
		return this.getDbmsQualifierName().matches(PCUtils.globToRegex(trimmed));
	}

	default String parameterToColumnName(final Parameter p) {
		if (!p.isAnnotationPresent(Column.class)) {
			if (p.isNamePresent()) {
				return this.fieldToColumnName(p.getName());
			} else {
				throw new NoNameException("No name present on: " + p + ", add @Column or keep parameter names during compilation.");
			}
		} else {
			final Column colAnno = p.getAnnotation(Column.class);
			if (colAnno.name().isEmpty()) {
				if (p.isNamePresent()) {
					return this.fieldToColumnName(p.getName());
				} else {
					throw new NoNameException("No name present on: " + p + ", add @Column or keep parameter names during compilation.");
				}
			} else {
				return colAnno.name();
			}
		}
	}

	<T extends DatabaseEntry> void prepareDeleteSQL(PreparedStatement stmt, AbstractDBTable<? extends T> instance, T data)
			throws SQLException;

	<T extends DatabaseEntry> void prepareInsertSQL(PreparedStatement stmt, AbstractDBTable<? extends T> instance, T data)
			throws SQLException;

	<T extends DatabaseEntry> void
			prepareSelectCountNotNullSQL(PreparedStatement stmt, SQLQueryable<? extends T> instance, String[] notNullKeys, T data)
					throws SQLException;

	<T extends DatabaseEntry> void prepareSelectCountUniqueSQL(
			PreparedStatement stmt,
			SQLQueryable<? extends T> instance,
			String[][] uniqueKeys,
			boolean[][] nullable,
			T data)
			throws SQLException;

	<T extends DatabaseEntry> void prepareSelectSQL(PreparedStatement stmt, SQLQueryable<? extends T> instance, T data) throws SQLException;

	<T extends DatabaseEntry> void prepareSelectUniqueSQL(
			final PreparedStatement stmt,
			final SQLQueryable<? extends T> table,
			final String[][] uniqueKeys,
			final boolean[][] nullable,
			final T data)
			throws SQLException;

	<T extends DatabaseEntry> void prepareUpdateSQL(PreparedStatement stmt, AbstractDBTable<? extends T> instance, T data)
			throws SQLException;

	default <T extends DatabaseEntry> String resolveSQLQualifiers(final SQLQueryable<? extends T> table, final String value) {
		return this.resolveSQLQualifiers(table,
				value,
				PCUtils.hashMap(DatabaseEntryUtils.TABLE_NAME_KEY, table.getQualifiedName()),
				s -> Optional.empty());
	}

	<T extends DatabaseEntry> String resolveSQLQualifiers(
			SQLQueryable<? extends T> table,
			String input,
			Map<String, String> data,
			Function<String, Optional<String>> func);

	default <T extends DatabaseEntry> String
			resolveSQLQualifiers(final SQLQueryable<? extends T> table, final String input, final Map<String, String> data) {
		return this.resolveSQLQualifiers(table, input, data, s -> Optional.empty());
	}

	void setColumnTypeProvider(ColumnTypeProvider columnTypeProvider);

	void setEntryInstanceProvider(EntryInstanceProvider entryInstanceProvider);

	void setFunctionResolver(SQLFunctionResolver functionResolver);

	void setHintScanner(HintScanner hintScanner);

	void setStructureVisitor(SQLStructureVisitor structureVisitor);

	void appendColumnTypes(ColumnTypeRegistry addColumnTypeRegistry);

	void appendEncodingTypes(EncodingTypeRegistry encodingTypeRegistry);

	default ColumnData getColumnForMember(final SQLQueryable<?> table, final String fieldName) {
		return this.getColumnForMember(table.getStructure(), fieldName);
	}

	ColumnData getColumnForMember(SQLQueryableStructure structure, String fieldName);

	@Deprecated
	<T extends DatabaseEntry> ColumnData[] getUpdateGeneratedColumns(AbstractDBTable<? extends T> table);

	@Deprecated
	<T extends DatabaseEntry> String[] getUpdateGeneratedColumnsNames(AbstractDBTable<? extends T> table);

	SQLQueryableHookManager getQueryableHookManager();

	void setQueryableHookManager(SQLQueryableHookManager queryableHookManager);

	<T extends DatabaseEntry> String[] getUpdateColumnsExpr(AbstractDBTable<? extends T> table);

	<T extends DatabaseEntry> BitSet computeInsertColumnMask(final AbstractDBTable<? extends T> table, T data);

	<T extends DatabaseEntry> String getPreparedSelectAllSQL(SQLQueryable<? extends T> queryable, int count);

	<T extends DatabaseEntry> String getPreparedDeleteAllSQL(AbstractDBTable<? extends T> queryable, int size);

	<T extends DatabaseEntry> Object[] getPrimaryKeyValues(SQLQueryable<? extends T> queryable, T data);

	DatabaseScanner getDatabaseScanner();

	void setDatabaseScanner(DatabaseScanner scanner);

	default String[][] getUniqueKeys(final Map<String, Object>[] uniqueValues) {
		return Arrays.stream(uniqueValues).map(map -> map.keySet().stream().toArray(String[]::new)).toArray(String[][]::new);
	}

	default boolean[][] getNullValues(final Map<String, Object>[] uniqueValues) {
		final boolean[][] isNull = new boolean[uniqueValues.length][];

		for (int i = 0; i < uniqueValues.length; i++) {
			final Map<String, Object> map = uniqueValues[i];
			isNull[i] = new boolean[map.size()];

			int j = 0;
			for (final Object value : map.values()) {
				isNull[i][j++] = value == null;
			}
		}

		return isNull;
	}

	default QueryableFactory getQueryableFactory(final Class<? extends SQLQueryable<?>> type) {
		if (Modifier.isAbstract(type.getModifiers())) {
			throw new IllegalStateException(
					"Queryable proxies are disabled for " + type.getName() + ". Use a ProxyDatabaseEntryUtils instead.");
		}
		return QueryableFactory.REFLECTIVE;
	}

	default <T extends SQLQueryable<?>> T createQueryable(final Class<T> type, final Object... arguments) {
		return this.getQueryableFactory(type).create(type, arguments);
	}

	default <T extends SQLQueryable<?>> T
			createQueryable(final Class<T> type, final Constructor<?> constructor, final Object... arguments) {
		return this.getQueryableFactory(type).create(type, constructor, arguments);
	}

	default void initializeQueryable(final SQLQueryable<?> queryable) {
	}

}
