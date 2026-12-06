package lu.kbra.pclib.db.domain.dialect;

import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import lu.kbra.pclib.PCUtils;
import lu.kbra.pclib.db.domain.Qualified;
import lu.kbra.pclib.db.domain.column.ColumnData;
import lu.kbra.pclib.db.domain.query.QueryStructure;
import lu.kbra.pclib.db.domain.table.DatabaseStructure;
import lu.kbra.pclib.db.domain.table.TableStructure;
import lu.kbra.pclib.db.domain.view.ViewStructure;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.migration.MigrationPhase;
import lu.kbra.pclib.db.migration.compare.SchemaDelta;
import lu.kbra.pclib.db.table.AbstractDBTable;
import lu.kbra.pclib.db.transaction.TransactionOption;

public interface SQLStructureVisitor extends SQLStructureVisitorOptionsOwner {

	<B extends SQLQueryable<T>, T extends DatabaseEntry> String count(B queryable);

	String create(DatabaseStructure db);

	String[] create(TableStructure table);

	String create(TableStructure table, ColumnData column);

	String[] create(ViewStructure view);

	String drop(DatabaseStructure databaseStructure);

	String drop(TableStructure tableStructure);

	String drop(ViewStructure tableStructure);

	default String memberToColumnName(final String name) {
		return PCUtils.camelCaseToSnakeCase(name);
	}

	String getQueryableName(String name, Map<String, Object> queryableHints);

	String getQueryableName(Class<? extends SQLQueryable<?>> tableClass, Map<String, Object> queryableHints);

	default String getQueryableName(final String camelCase) {
		return PCUtils.camelCaseToSnakeCase(camelCase.replaceAll("(Table|View)$", ""));
	}

	String[] getQueryableNameParts(Class<? extends SQLQueryable<?>> tableClazz, Map<String, Object> queryableHints);

	<T extends DatabaseEntry> String getTruncateSQL(AbstractDBTable<T> queryable);

	String[] unqualifyName(@Qualified String qualifiedName);

	default String lastUnqualifiedName(@Qualified final String qualifiedName) {
		final String[] arr = this.unqualifyName(qualifiedName);
		if (arr.length == 0) {
			return null;
		}
		return arr[arr.length - 1];
	}

	default @Qualified String lastQualifiedName(@Qualified final String qualifiedName) {
		final String[] arr = this.unqualifyName(qualifiedName);
		if (arr.length == 0) {
			return null;
		}
		return this.qualifiedName(arr[arr.length - 1]);
	}

	@Qualified
	String qualifiedName(Class<? extends SQLQueryable<?>> clazz, Map<String, Object> queryableHints);

	@Qualified
	String qualifiedName(final String name);

	default @Qualified String qualifiedName(final String... names) {
		return Arrays.stream(names).map(this::qualifiedName).collect(Collectors.joining("."));
	}

	<B extends AbstractDBTable<T>, T extends DatabaseEntry> String safeDelete(B table, String[] whereColumns);

	<B extends AbstractDBTable<T>, T extends DatabaseEntry> String safeDelete(B table, String[] whereColumns, int count);

	<B extends AbstractDBTable<T>, T extends DatabaseEntry> String safeInsert(B table, String[] columns);

	default <B extends AbstractDBTable<T>, T extends DatabaseEntry> String safeInsertExpr(
			final B table, final String[] columns, final String[] expressions) {
		final String keys = Arrays.stream(columns).map(this::qualifiedName).collect(Collectors.joining(", "));
		return String.format("INSERT INTO %s (%s) VALUES (%s);",
				table.getStructure().getQualifiedName(), keys, String.join(", ", expressions));
	}

	<B extends SQLQueryable<T>, T extends DatabaseEntry> String safeSelect(B table, String[] whereColumns);

	<B extends SQLQueryable<T>, T extends DatabaseEntry> String safeSelect(B table, String[] whereColumns, int count);

	<B extends SQLQueryable<T>, T extends DatabaseEntry> String safeSelect(B table, String[] columns, String[] whereColumns);

	<B extends SQLQueryable<T>, T extends DatabaseEntry> String safeSelect(B table, String[] columns, String[] whereColumns, int count);

	<B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelect(B table, String[] columns, String[] whereColumns, LockMode lockMode);

	<B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelect(B table, String[] columns, String[] whereColumns, LockMode lockMode, int count);

	<B extends SQLQueryable<T>, T extends DatabaseEntry> String

			safeSelect(SQLQueryable<T> instance, String[] cols, boolean limit, boolean offset);

	<B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelect(SQLQueryable<T> instance, String[] columns, String[] whereColumns, boolean limit, boolean offset);

	<B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelectCountUniqueCollision(B instance, String[][] uniqueKeys, final boolean[][] nullable);

	<B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelectUniqueCollision(B instance, String[][] uniqueKeys, final boolean[][] nullable);

	<B extends AbstractDBTable<T>, T extends DatabaseEntry> String safeUpdate(B table, String[] setColumns, String[] whereColumns);

	<B extends AbstractDBTable<T>, T extends DatabaseEntry> String safeUpdateExpr(B table, String[] setColumns, String[] whereColumns);

	default <B extends SQLQueryable<T>, T extends DatabaseEntry> String schemaName(final B table) {
		return null;
	}

	String lockModeToString(LockMode lockMode);

	String buildQuerySql(SQLQueryable<?> instance, final Object[] params, QueryStructure queryStructure);

	default String getDefaultSchema() {
		return null;
	}

	Map<DbmsCapability, Boolean> getCapabilities();

	default boolean supports(final DbmsCapability capability) {
		return Boolean.TRUE.equals(this.getCapabilities().get(capability));
	}

	String statementToString(Statement stmt);

	String[] buildTransactionOptions(Set<TransactionOption> options);

	Map<MigrationPhase, List<String>> migrate(final SchemaDelta delta);

}
