package lu.kbra.pclib.db.domain.dialect;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import lu.kbra.pclib.PCUtils;
import lu.kbra.pclib.datastructure.tuple.Pair;
import lu.kbra.pclib.datastructure.tuple.Tuples;
import lu.kbra.pclib.db.annotations.entry.ForeignKey.DeferMode;
import lu.kbra.pclib.db.annotations.entry.Generated;
import lu.kbra.pclib.db.annotations.view.OrderBy;
import lu.kbra.pclib.db.annotations.view.Table;
import lu.kbra.pclib.db.domain.Qualified;
import lu.kbra.pclib.db.domain.column.ColumnData;
import lu.kbra.pclib.db.domain.column.meta.DefaultColumnHints;
import lu.kbra.pclib.db.domain.column.type.EncodingType;
import lu.kbra.pclib.db.domain.query.QueryParameterPart;
import lu.kbra.pclib.db.domain.query.QueryStructure;
import lu.kbra.pclib.db.domain.table.CheckData;
import lu.kbra.pclib.db.domain.table.ConstraintData;
import lu.kbra.pclib.db.domain.table.DatabaseStructure;
import lu.kbra.pclib.db.domain.table.DefaultQueryHints;
import lu.kbra.pclib.db.domain.table.ForeignKeyData;
import lu.kbra.pclib.db.domain.table.ForeignKeyData.OnAction;
import lu.kbra.pclib.db.domain.table.IndexData;
import lu.kbra.pclib.db.domain.table.PrimaryKeyData;
import lu.kbra.pclib.db.domain.table.TableStructure;
import lu.kbra.pclib.db.domain.table.UniqueData;
import lu.kbra.pclib.db.domain.table.meta.DefaultQueryableHints;
import lu.kbra.pclib.db.domain.view.UnionTableStructure;
import lu.kbra.pclib.db.domain.view.ViewColumnStructure;
import lu.kbra.pclib.db.domain.view.ViewCommonTableExpressionStructure;
import lu.kbra.pclib.db.domain.view.ViewOrderStructure;
import lu.kbra.pclib.db.domain.view.ViewStructure;
import lu.kbra.pclib.db.domain.view.ViewTableStructure;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.migration.MigrationPhase;
import lu.kbra.pclib.db.migration.compare.ColumnAdded;
import lu.kbra.pclib.db.migration.compare.ColumnNullableChanged;
import lu.kbra.pclib.db.migration.compare.ColumnRemoved;
import lu.kbra.pclib.db.migration.compare.ColumnRenamed;
import lu.kbra.pclib.db.migration.compare.ColumnTypeChanged;
import lu.kbra.pclib.db.migration.compare.ConstraintAdded;
import lu.kbra.pclib.db.migration.compare.ConstraintChanged;
import lu.kbra.pclib.db.migration.compare.ConstraintRemoved;
import lu.kbra.pclib.db.migration.compare.SchemaChange;
import lu.kbra.pclib.db.migration.compare.SchemaDelta;
import lu.kbra.pclib.db.migration.compare.TableAdded;
import lu.kbra.pclib.db.migration.compare.TableNameChanged;
import lu.kbra.pclib.db.migration.compare.TableRemoved;
import lu.kbra.pclib.db.table.AbstractDBTable;
import lu.kbra.pclib.db.transaction.DefaultTransactionOption;
import lu.kbra.pclib.db.transaction.TransactionOption;

public abstract class AbstractSQLStructureVisitor implements SQLStructureVisitor {

	private final Map<DbmsCapability, Boolean> capabilities = new EnumMap<>(DbmsCapability.class);
	private final Map<String, Object> options = new HashMap<>();

	protected AbstractSQLStructureVisitor() {
	}

	@Override
	public Map<MigrationPhase, List<String>> migrate(final SchemaDelta delta) {
		if (delta == null || delta.isEmpty()) {
			return Collections.emptyMap();
		}

		final List<SchemaChange> changes = new ArrayList<>(delta.getChanges());

		final Map<MigrationPhase, List<String>> result = new EnumMap<>(MigrationPhase.class);

		for (final SchemaChange change : changes) {
			final List<Pair<MigrationPhase, String[]>> x = this.migrateSchemaChange(change);

			x.forEach(sql -> {
				if (sql == null || !sql.hasValue() || sql.getValue().length == 0) {
					return;
				}

				Collections.addAll(result.computeIfAbsent(sql.getKey(), k -> new ArrayList<>()), sql.getValue());
			});
		}

		result.values().forEach(l -> l.removeIf(c -> c == null || c.trim().isEmpty()));

		return result;
	}

	protected List<Pair<MigrationPhase, String[]>> migrateSchemaChange(final SchemaChange change) {
		if (change instanceof TableAdded) {
			return Arrays.asList(Tuples.readOnly(MigrationPhase.ADD_TABLE, this.migrateTableAdded((TableAdded) change)));
		}
		if (change instanceof TableRemoved) {
			return Arrays.asList(Tuples.readOnly(MigrationPhase.REMOVE_TABLES, this.migrateTableRemoved((TableRemoved) change)));
		}
		if (change instanceof TableNameChanged) {
			return Arrays.asList(Tuples.readOnly(MigrationPhase.RENAME_TABLES, this.migrateTableNameChanged((TableNameChanged) change)));
		}
		if (change instanceof ColumnAdded) {
			return Arrays.asList(Tuples.readOnly(MigrationPhase.ADD_COLUMNS, this.migrateColumnAdded((ColumnAdded) change)));
		}
		if (change instanceof ColumnRenamed) {
			final List<Pair<MigrationPhase, String[]>> steps = new ArrayList<>();
			if (!Objects.equals(((ColumnRenamed) change).getOldColumn().getType().getEncodingType().build(),
					((ColumnRenamed) change).getNewColumn().getType().getEncodingType().build())) {
				steps.add(Tuples.readOnly(MigrationPhase.CHANGE_COLUMNS,
						this.migrateColumnTypeChanged(new ColumnTypeChanged(((ColumnRenamed) change).getTableStructure(),
								((ColumnRenamed) change).getNewColumn(), // new name because CHANGE_COLUMNS is after RENAME_COLUMNS
								((ColumnRenamed) change).getNewColumn()))));
			}
			if (((ColumnRenamed) change).getOldColumn().isNullable() != ((ColumnRenamed) change).getNewColumn().isNullable()) {
				steps.add(Tuples.readOnly(MigrationPhase.CHANGE_COLUMNS,
						this.migrateColumnNullableChanged(new ColumnNullableChanged(((ColumnRenamed) change).getTableStructure(),
								((ColumnRenamed) change).getNewColumn(), // new name because CHANGE_COLUMNS is after RENAME_COLUMNS
								((ColumnRenamed) change).getNewColumn()))));
			}
			steps.add(Tuples.readOnly(MigrationPhase.RENAME_COLUMNS, this.migrateColumnRenamed((ColumnRenamed) change)));
			return steps;
		}
		if (change instanceof ColumnRemoved) {
			return Arrays.asList(Tuples.readOnly(MigrationPhase.REMOVE_COLUMNS, this.migrateColumnRemoved((ColumnRemoved) change)));
		}
		if (change instanceof ColumnTypeChanged) {
			return Arrays.asList(Tuples.readOnly(MigrationPhase.CHANGE_COLUMNS, this.migrateColumnTypeChanged((ColumnTypeChanged) change)));
		}
		if (change instanceof ColumnNullableChanged) {
			return Arrays.asList(
					Tuples.readOnly(MigrationPhase.CHANGE_COLUMNS, this.migrateColumnNullableChanged((ColumnNullableChanged) change)));
		}
		if (change instanceof ConstraintAdded) {
			return Arrays.asList(Tuples.readOnly(MigrationPhase.ADD_CONSTRAINTS, this.migrateConstraintAdded((ConstraintAdded) change)));
		}
		if (change instanceof ConstraintRemoved) {
			return Arrays
					.asList(Tuples.readOnly(MigrationPhase.REMOVE_CONSTRAINTS, this.migrateConstraintRemoved((ConstraintRemoved) change)));
		}
		if (change instanceof ConstraintChanged) {
			return Arrays
					.asList(Tuples.readOnly(MigrationPhase.CHANGE_CONSTRAINTS, this.migrateConstraintChanged((ConstraintChanged) change)));
		}

		throw new UnsupportedOperationException("Unsupported schema change: " + change.getClass().getName());
	}

	protected String[] migrateTableAdded(final TableAdded change) {
		return this.create(change.getTable());
	}

	protected String[] migrateTableRemoved(final TableRemoved change) {
		return new String[] { this.drop(change.getTable()) };
	}

	protected String[] migrateTableNameChanged(final TableNameChanged change) {
		return new String[] { this.renameTable(change.getOldName(), change.getNewName()) };
	}

	protected String[] migrateColumnAdded(final ColumnAdded change) {
		return new String[] { this.addColumn(change.getTableStructure(), change.getColumn()) };
	}

	protected String[] migrateColumnRemoved(final ColumnRemoved change) {
		return new String[] { this.dropColumn(change.getTableStructure(), change.getColumn()) };
	}

	protected String[] migrateColumnRenamed(final ColumnRenamed change) {
		return new String[] {
				this.renameColumn(change.getTableStructure().getNameParts(),
						change.getOldColumn().getLocalName(),
						change.getNewColumn().getLocalName()) };
	}

	protected String[] migrateColumnTypeChanged(final ColumnTypeChanged change) {
		return new String[] {
				this.alterColumnType(change.getTableStructure(),
						change.getOldColumn(),
						change.getNewColumn().getType().getEncodingType()) };
	}

	protected String[] migrateColumnNullableChanged(final ColumnNullableChanged change) {
		return new String[] { this.alterColumnNullable(change.getTableStructure(), change.getOldColumn(), change.getNewColumn()) };
	}

	protected String renameTable(final String[] oldName, final String[] newName) {
		return "ALTER TABLE " + this.qualifiedName(oldName) + " RENAME TO " + this.qualifiedName(newName[newName.length - 1]) + ";";
	}

	protected String renameColumn(final String[] tableName, final String oldName, final String newName) {
		return "ALTER TABLE " + this.qualifiedName(tableName) + " RENAME COLUMN " + this.qualifiedName(oldName) + " TO "
				+ this.qualifiedName(newName) + ";";
	}

	protected String addColumn(final TableStructure table, final ColumnData column) {
		return "ALTER TABLE " + table.getQualifiedName() + " ADD COLUMN " + this.create(table, column) + ";";
	}

	protected String dropColumn(final TableStructure table, final ColumnData column) {
		return "ALTER TABLE " + table.getQualifiedName() + " DROP COLUMN " + this.qualifiedName(column.getLocalName()) + ";";
	}

	protected String[] migrateConstraintAdded(final ConstraintAdded change) {
		final TableStructure table = change.getTable();
		final ConstraintData constraint = change.getNewConstraint();

		return new String[] { "ALTER TABLE " + table.getQualifiedName() + " ADD " + this.buildConstraint(constraint) + ";" };
	}

	protected String[] migrateConstraintRemoved(final ConstraintRemoved change) {
		final TableStructure table = change.getTable();
		final ConstraintData constraint = change.getOldConstraint();

		final String tableName = table.getQualifiedName();
		final String constraintName = this.qualifiedName(constraint.getName());

		if (constraint instanceof ForeignKeyData) {
			return new String[] { "ALTER TABLE " + tableName + " DROP FOREIGN KEY " + constraintName + ";" };
		}
		if (constraint instanceof UniqueData || constraint instanceof IndexData) {
			return new String[] { "ALTER TABLE " + tableName + " DROP INDEX " + constraintName + ";" };
		}
		if (constraint instanceof CheckData) {
			return new String[] { "ALTER TABLE " + tableName + " DROP CHECK " + constraintName + ";" };
		}
		if (constraint instanceof PrimaryKeyData) {
			return new String[] { "ALTER TABLE " + tableName + " DROP PRIMARY KEY;" };
		}

		throw new UnsupportedOperationException("Unsupported constraint type: " + constraint.getClass().getName());
	}

	protected String[] migrateConstraintChanged(final ConstraintChanged change) {
		final TableStructure table = change.getTable();
		final ConstraintData oldConstraint = change.getOldConstraint();
		final ConstraintData newConstraint = change.getNewConstraint();

		final String tableName = table.getQualifiedName();

		if (oldConstraint instanceof IndexData && newConstraint instanceof IndexData) {
			final IndexData oldIndex = (IndexData) oldConstraint;
			final IndexData newIndex = (IndexData) newConstraint;

			final String drop = "DROP INDEX " + this.qualifiedName(oldIndex.getName()) + " ON " + tableName + ";";
			final String add = "ALTER TABLE " + tableName + " ADD INDEX " + this.qualifiedName(newIndex.getName()) + " ("
					+ this.escapeList(newIndex.getColumns()) + ");";

			return new String[] { drop, add };
		}

		final String drop = "ALTER TABLE " + tableName + " DROP " + this.qualifiedName(oldConstraint.getName());
		final String add = "ALTER TABLE " + tableName + " ADD " + this.buildConstraint(newConstraint);

		return new String[] { drop, add };
	}

	protected String alterColumnType(final TableStructure table, final ColumnData name, final EncodingType<?> newType) {
		final String tableName = table.getQualifiedName();
		final String columnName = name.getLocalQualifiedName();

		return "ALTER TABLE " + tableName + " ALTER COLUMN " + columnName + " TYPE " + newType.build() + ";";
	}

	protected String alterColumnNullable(final TableStructure table, final ColumnData name, final ColumnData newNullable) {
		final String tableName = table.getQualifiedName();
		final String columnName = name.getLocalQualifiedName();

		if (newNullable.isNullable()) {
			return "ALTER TABLE " + tableName + " ALTER COLUMN " + columnName + " DROP NOT NULL";
		}

		return "ALTER TABLE " + tableName + " ALTER COLUMN " + columnName + " SET NOT NULL";
	}

	@Override
	public String[] buildTransactionOptions(final Set<TransactionOption> options) {
		final List<String> lines = new ArrayList<>();

		for (final TransactionOption option : options) {
			this.buildTransactionOption(option, options, lines);
		}

		return lines.toArray(new String[0]);
	}

	protected void buildTransactionOption(final TransactionOption option, final Set<TransactionOption> options2, final List<String> lines) {
		if (this.supports(DbmsCapability.DEFERRABLE_FOREIGN_KEY)) {
			if (option == DefaultTransactionOption.DEFER_FOREIGN_KEYS) {
				lines.add("SET CONSTRAINTS ALL DEFERRED;");
			} else if (option == DefaultTransactionOption.IMMEDIATE_FOREIGN_KEYS) {
				lines.add("SET CONSTRAINTS ALL IMMEDIATE;");
			}
		}
	}

	@Override
	public String buildQuerySql(final SQLQueryable<?> instance, final Object[] params, final QueryStructure queryStructure) {
		final String[] returnColumns = queryStructure.getReturnColumns();

		final StringBuilder sql = new StringBuilder("SELECT ");
		if (queryStructure.isDistinct()) {
			sql.append("DISTINCT ");
		}
		sql.append(Arrays.stream(returnColumns).map(this::qualifiedName).collect(Collectors.joining(", ")));
		sql.append(" FROM ").append(instance.getQualifiedName()).append("\n");

		for (final ViewTableStructure join : queryStructure.getJoinTables()) {
			sql.append(this.joinKeyword(join.getJoinType())).append(" ").append(join.getQualifiedName());

			if (join.getAlias() != null) {
				sql.append(" AS ").append(join.getAlias());
			}

			sql.append(" ON ").append(join.getOn()).append("\n");
		}

		final List<String> where = new ArrayList<>();
		for (int i = 0; i < queryStructure.getParameters().length; i++) {
			final QueryParameterPart part = queryStructure.getParameters()[i];

			if (!part.isIncludeInCondition() || part.isLimit() || part.isOffset()) {
				continue;
			}

			String thisWhere;

			if (part.isList()) {
				final Object obj = params[i];
				if (obj == null && part.isIgnoreNull()) {
					continue;
				}

				final int paramCount = obj == null ? 0
						: obj instanceof Collection ? ((Collection<?>) obj).size()
						: obj.getClass().isArray() ? Array.getLength(obj)
						: -1;

				if (paramCount == -1) {
					throw new IllegalArgumentException(
							"Parameter index: " + i + " of type " + obj.getClass() + " doesn't match Collection nor is an array.");
				}

				if (paramCount == 0 && part.isIgnoreNull()) {
					continue;
				}

				if (part.getBooleanHint(DefaultQueryHints.PARAM_ANY)) {
					if (this.supports(DbmsCapability.WHERE_IN_TUPLES)) {
						final StringBuilder s = new StringBuilder();
						final boolean singleColumn = part.getColumns().length == 1;

						for (int j = 0; j < paramCount; j++) {
							if (!singleColumn) {
								s.append("(");
							}

							for (int k = 0; k < part.getColumns().length; k++) {
								s.append("?");
								if (k != part.getColumns().length - 1) {
									s.append(", ");
								}
							}

							if (!singleColumn) {
								s.append(")");
							}
							if (j != paramCount - 1) {
								s.append(", ");
							}
						}

						final String columns = singleColumn ? part.getColumns()[0] : "(" + String.join(",", part.getColumns()) + ")";
						thisWhere = columns + " IN (" + s + ")";
					} else {
						final String whereClause = Arrays.stream(part.getColumns())
								.map(column -> column + " = ?")
								.collect(Collectors.joining(" AND ", "(", ")"));

						final StringBuilder s = new StringBuilder();
						for (int j = 0; j < paramCount; j++) {
							s.append(whereClause);
							if (j != paramCount - 1) {
								s.append(" OR ");
							}
						}
						thisWhere = s.toString();
					}
				} else if (part.getBooleanHint(DefaultQueryHints.PARAM_ALL)) {
					final String whereClause = Arrays.stream(part.getColumns())
							.map(column -> column + " = ?")
							.collect(Collectors.joining(" AND ", "(", ")"));

					final StringBuilder s = new StringBuilder();
					for (int j = 0; j < paramCount; j++) {
						s.append(whereClause);
						if (j != paramCount - 1) {
							s.append(" AND ");
						}
					}
					thisWhere = s.toString();
				} else {
					throw new IllegalArgumentException("List isn't @Any nor @All.");
				}
			} else if (part.isEntry()) {
				if (part.getColumns() == null) {
					throw new IllegalArgumentException("DatabaseEntry param should have PARAM_COLUMNS hint.");
				}
				thisWhere = Arrays.stream(part.getColumns()).map(column -> column + " = ?").collect(Collectors.joining(" AND ", "(", ")"));
			} else if (part.isIgnoreNull()) {
				thisWhere = "(" + this.cast(part.getType().getEncodingType()) + " IS NULL OR ? " + part.getComparator() + " "
						+ this.qualifiedName(part.getColumn()) + ")";
			} else if (part.isNullable()) {
				thisWhere = "(" + this.qualifiedName(part.getColumn()) + " " + part.getComparator() + " ? OR ("
						+ this.qualifiedName(part.getColumn()) + " IS NULL AND " + this.cast(part.getType().getEncodingType())
						+ " IS NULL))";
			} else {
				thisWhere = this.qualifiedName(part.getColumn()) + " " + part.getComparator() + " ?";
			}

			if (part.getBooleanHint(DefaultQueryHints.PARAM_OR_IS_NULL)) {
				if (part.getColumns() != null && part.getColumns().length != 0) {
					thisWhere = "(" + thisWhere + " OR "
							+ Arrays.stream(part.getColumns())
									.map(c -> this.qualifiedName(c) + " IS NULL")
									.collect(Collectors.joining(" AND ", "(", ")"))
							+ ")";
				} else {
					thisWhere = "(" + thisWhere + " OR " + this.qualifiedName(part.getColumn()) + " IS NULL)";
				}
			}

			if (part.isInverted()) {
				thisWhere = "NOT (" + thisWhere + ")";
			}

			where.add(thisWhere);
		}

		if (!where.isEmpty()) {
			sql.append("WHERE (").append(String.join(" AND ", where)).append(")\n");
		}

		if (queryStructure.getCondition() != null) {
			if (where.isEmpty()) {
				sql.append("WHERE (");
			} else {
				sql.append("AND (");
			}
			sql.append(queryStructure.getCondition()).append(")\n");
		}

		if (queryStructure.getOrderBy().length != 0) {
			sql.append("ORDER BY ")
					.append(Arrays.stream(queryStructure.getOrderBy())
							.map(c -> c.getExpression()
									+ (c.getType() == null || c.getType() == OrderBy.Type.NONE ? "" : " " + c.getType()))
							.collect(Collectors.joining(", ")))
					.append("\n");
		}

		if (queryStructure.getGroupBy().length != 0) {
			sql.append("GROUP BY ").append(Arrays.stream(queryStructure.getGroupBy()).collect(Collectors.joining(", "))).append("\n");
		}

		if (queryStructure.isLimit()) {
			sql.append("LIMIT ?\n");
		}

		if (queryStructure.isOffset()) {
			sql.append("OFFSET ?\n");
		}

		sql.deleteCharAt(sql.length() - 1).append(";");
		return sql.toString();
	}

	protected String cast(final EncodingType<?> encodingType) {
		return "?";
	}

	@Override
	public <B extends SQLQueryable<T>, T extends DatabaseEntry> String count(final B queryable) {
		return String.format("SELECT COUNT(*) AS %s FROM %s;", this.qualifiedName("count"), queryable.getStructure().getQualifiedName());
	}

	@Override
	public String[] create(final TableStructure table) {
		final List<String> statements = new ArrayList<>();
		Collections.addAll(statements, this.getCreateStatements(table, DefaultQueryableHints.CREATE_BEFORE));
		Collections.addAll(statements, this.createTable(table));
		Collections.addAll(statements, this.getCreateStatements(table, DefaultQueryableHints.CREATE_AFTER));
		return statements.toArray(new String[0]);
	}

	protected String[] getCreateStatements(final TableStructure table, final String hint) {
		final List<Map<String, Object>> hints = table.getHint(DefaultQueryableHints.CREATE, Collections.emptyList());
		return hints.stream()
				.map(group -> (String[]) group.get(hint))
				.filter(Objects::nonNull)
				.flatMap(Arrays::stream)
				.toArray(String[]::new);
	}

	/** Physical table DDL without one-time @Create statements. */
	protected String[] createTable(final TableStructure table) {
		final StringBuilder sb = new StringBuilder();
		sb.append("CREATE TABLE ");
		sb.append(table.getQualifiedName());
		sb.append(" (\n");

		final List<String> definitions = new ArrayList<>();
		final ColumnData inlinePrimaryKey = this.findInlinePrimaryKey(table);

		for (final ColumnData col : table.getColumns()) {
			definitions.add("  " + this.buildColumn(table, col, col == inlinePrimaryKey));
		}

		if (table.getConstraints() != null) {
			for (final ConstraintData constraint : table.getConstraints()) {
				if (inlinePrimaryKey != null && constraint instanceof PrimaryKeyData) {
					continue;
				}
				final String con = this.buildConstraint(constraint);
				if (con == null) {
					continue;
				}
				definitions.add("  " + con);
			}
		}

		sb.append(String.join(",\n", definitions));
		sb.append("\n)");

		if (this.supports(DbmsCapability.TABLE_CHARACTER_SET) && table.hasHint(DefaultQueryableHints.CHARACTER_SET)) {
			sb.append(" CHARACTER SET ").append(table.getStringHint(DefaultQueryableHints.CHARACTER_SET));
		}
		if (this.supports(DbmsCapability.TABLE_ENGINE) && table.hasHint(DefaultQueryableHints.ENGINE)) {
			sb.append(" ENGINE=").append(table.getStringHint(DefaultQueryableHints.ENGINE));
		}

		sb.append(";\n");
		return new String[] { sb.toString() };
	}

	@Override
	public String create(final TableStructure table, final ColumnData column) {
		return this.buildColumn(table, column, this.findInlinePrimaryKey(table) == column);
	}

	@Override
	public String[] create(final ViewStructure view) {
		if (view.getCustomSQL() != null && !view.getCustomSQL().trim().isEmpty()) {
			return new String[] { view.getCustomSQL() };
		}

		final StringBuilder sql = new StringBuilder();
		sql.append("CREATE VIEW ").append(view.getQualifiedName()).append(" AS \n");

		if (view.getWithTables().length != 0) {
			for (int i = 0; i < view.getWithTables().length; i++) {
				final ViewCommonTableExpressionStructure with = view.getWithTables()[i];
				sql.append(i == 0 ? "WITH " : ", ");
				sql.append(with.getName()).append(" AS (\n").append(this.buildWithSQL(with)).append("\n)\n");
			}
		}

		sql.append(this.buildSelectBody(view)).append(";");
		return new String[] { this.drop(view), sql.toString() };
	}

	@Override
	public String drop(final DatabaseStructure databaseStructure) {
		return "DROP DATABASE IF EXISTS " + databaseStructure.getQualifiedName() + ";";
	}

	@Override
	public String drop(final TableStructure tableStructure) {
		return "DROP TABLE IF EXISTS " + tableStructure.getQualifiedName() + ";";
	}

	@Override
	public String drop(final ViewStructure tableStructure) {
		return "DROP VIEW IF EXISTS " + tableStructure.getQualifiedName() + ";";
	}

	@Override
	public Map<String, Object> getOptions() {
		return this.options;
	}

	@Override
	public String getQueryableName(final String givenName, final Map<String, Object> queryableHints) {
		final String name = (String) queryableHints.get(DefaultQueryableHints.NAME_OVERRIDE);
		return name == null || name.trim().isEmpty() ? this.getQueryableName(givenName) : name;
	}

	@Override
	public String getQueryableName(final Class<? extends SQLQueryable<?>> tableClass, final Map<String, Object> queryableHints) {
		final String name = (String) queryableHints.get(DefaultQueryableHints.NAME_OVERRIDE);
		return name == null || name.trim().isEmpty()
				? this.getQueryableName((tableClass.isAnonymousClass() ? tableClass.getSuperclass() : tableClass).getSimpleName())
				: name;
	}

	@Override
	public String[] getQueryableNameParts(final Class<? extends SQLQueryable<?>> tableClass, final Map<String, Object> queryableHints) {
		final String name = (String) queryableHints.get(DefaultQueryableHints.NAME_OVERRIDE);
		return new String[] {
				name == null || name.trim().isEmpty()
						? this.getQueryableName((tableClass.isAnonymousClass() ? tableClass.getSuperclass() : tableClass).getSimpleName())
						: name };
	}

	@Override
	public <T extends DatabaseEntry> String getTruncateSQL(final AbstractDBTable<T> queryable) {
		return "TRUNCATE TABLE " + queryable.getStructure().getQualifiedName() + ";";
	}

	public boolean isRawExpression(final String identifier) {
		return identifier.indexOf(' ') >= 0 || identifier.indexOf('(') >= 0 || identifier.indexOf(')') >= 0 || identifier.indexOf(',') >= 0
				|| identifier.indexOf('\'') >= 0 || identifier.indexOf(';') >= 0;
	}

	@Override
	public @Qualified String qualifiedName(final Class<? extends SQLQueryable<?>> tableClass, final Map<String, Object> queryableHints) {
		return this.qualifiedName(this.getQueryableNameParts(tableClass, queryableHints));
	}

	@Override
	public @Qualified String qualifiedName(final String value) {
		if (value == null) {
			return null;
		}
		final String trimmed = value.trim();
		if (trimmed.startsWith(this.escapeStart()) && trimmed.endsWith(this.escapeEnd()) || trimmed.isEmpty() || trimmed.endsWith("*")
				|| this.isRawExpression(trimmed)) {
			return trimmed;
		}
		return this.escapeStart() + value.replace(this.escapeEnd(), this.escapeEnd() + this.escapeEnd()) + this.escapeEnd();
	}

	@Override
	public String[] unqualifyName(@Qualified final String qualifiedName) {
		if (qualifiedName == null || qualifiedName.trim().isEmpty()) {
			return new String[0];
		}
		if (qualifiedName.lastIndexOf(this.escapeEnd()) == -1 && qualifiedName.lastIndexOf(this.escapeStart()) == -1) {
			return new String[] { qualifiedName };
		}
		final String[] arr = qualifiedName.split(this.escapeEnd() + "." + this.escapeStart());
		arr[0] = arr[0].substring(1);
		arr[arr.length - 1] = arr[arr.length - 1].substring(0, arr[arr.length - 1].length() - 1);
		return arr;
	}

	@Override
	public <B extends AbstractDBTable<T>, T extends DatabaseEntry> String safeDelete(final B table, final String[] whereColumns) {
		return String.format("DELETE FROM %s WHERE %s;",
				table.getStructure().getQualifiedName(),
				Arrays.stream(whereColumns).map(c -> this.qualifiedName(c) + " = ?").collect(Collectors.joining(" AND ")));
	}

	@Override
	public <B extends AbstractDBTable<T>, T extends DatabaseEntry> String
			safeDelete(final B table, final String[] whereColumns, final int count) {
		final StringBuilder sql = new StringBuilder("DELETE FROM ");
		sql.append(table.getStructure().getQualifiedName());
		sql.append(" WHERE ");

		final String whereClause = Arrays.stream(whereColumns)
				.map(column -> this.qualifiedName(column) + " = ?")
				.collect(Collectors.joining(" AND ", "(", ")"));

		sql.append(" WHERE ");
		for (int i = 0; i < count; i++) {
			sql.append(whereClause);
			if (i != count - 1) {
				sql.append(" OR ");
			}
		}

		sql.append(';');
		return sql.toString();
	}

	@Override
	public <B extends AbstractDBTable<T>, T extends DatabaseEntry> String safeInsert(final B table, final String[] columns) {
		final StringBuilder sbKeys = new StringBuilder();
		final StringBuilder sbValues = new StringBuilder(3 * columns.length);
		for (int i = 0; i < columns.length; i++) {
			final String column = columns[i];
			if (i == columns.length - 1) {
				sbKeys.append(this.qualifiedName(column));
				sbValues.append("?");
			} else {
				sbKeys.append(this.qualifiedName(column)).append(", ");
				sbValues.append("?, ");
			}
		}
		return String.format("INSERT INTO %s (%s) VALUES (%s);",
				table.getStructure().getQualifiedName(),
				sbKeys.toString(),
				sbValues.toString());
	}

	@Override
	public <B extends SQLQueryable<T>, T extends DatabaseEntry> String safeSelect(final B table, final String[] whereColumns) {
		final StringBuilder sql = new StringBuilder("SELECT * FROM ");
		sql.append(table.getStructure().getQualifiedName());

		if (whereColumns != null && whereColumns.length != 0) {
			final String whereClause = Arrays.stream(whereColumns)
					.map(column -> this.qualifiedName(column) + " = ?")
					.collect(Collectors.joining(" AND "));

			sql.append(" WHERE ").append(whereClause);
		}

		sql.append(';');
		return sql.toString();
	}

	@Override
	public <B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelect(final B table, final String[] whereColumns, final int count) {
		final StringBuilder sql = new StringBuilder("SELECT * FROM ");
		sql.append(table.getStructure().getQualifiedName());

		if (whereColumns != null && whereColumns.length != 0) {
			final String whereClause = Arrays.stream(whereColumns)
					.map(column -> this.qualifiedName(column) + " = ?")
					.collect(Collectors.joining(" AND ", "(", ")"));

			sql.append(" WHERE ");
			for (int i = 0; i < count; i++) {
				sql.append(whereClause);
				if (i != count - 1) {
					sql.append(" OR ");
				}
			}
		}

		sql.append(';');
		return sql.toString();
	}

	@Override
	public <B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelect(final B table, final String[] columns, final String[] whereColumns, final int count) {
		return this.safeSelect(table, columns, whereColumns, null, count);
	}

	@Override
	public <B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelect(final B table, final String[] columns, final String[] whereColumns, final LockMode lockMode, final int count) {
		final StringBuilder sql = new StringBuilder("SELECT ");
		sql.append(Arrays.stream(columns).map(this::qualifiedName).collect(Collectors.joining(", ")));
		sql.append(" FROM ");
		sql.append(table.getStructure().getQualifiedName());

		if (whereColumns != null && whereColumns.length != 0) {
			final String whereClause = Arrays.stream(whereColumns)
					.map(column -> this.qualifiedName(column) + " = ?")
					.collect(Collectors.joining(" AND ", "(", ")"));

			sql.append(" WHERE ");
			for (int i = 0; i < count; i++) {
				sql.append(whereClause);
				if (i != count - 1) {
					sql.append(" OR ");
				}
			}
		}

		if (lockMode != null && lockMode != LockMode.NONE) {
			sql.append(" ").append(this.lockModeToString(lockMode));
		}

		sql.append(';');
		return sql.toString();
	}

	@Override
	public <B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelect(final B table, final String[] columns, final String[] whereColumns) {
		return this.safeSelect(table, columns, whereColumns, null);
	}

	@Override
	public <B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelect(final B table, final String[] columns, final String[] whereColumns, final LockMode lockMode) {
		final StringBuilder sql = new StringBuilder("SELECT ");
		sql.append(Arrays.stream(columns).map(this::qualifiedName).collect(Collectors.joining(", ")));
		sql.append(" FROM ");
		sql.append(table.getStructure().getQualifiedName());

		if (whereColumns != null && whereColumns.length != 0) {
			final String whereClause = Arrays.stream(whereColumns)
					.map(column -> this.qualifiedName(column) + " = ?")
					.collect(Collectors.joining(" AND "));

			sql.append(" WHERE ").append(whereClause);
		}

		if (lockMode != null && lockMode != LockMode.NONE) {
			sql.append(" ").append(this.lockModeToString(lockMode));
		}

		sql.append(';');
		return sql.toString();
	}

	@Override
	public String lockModeToString(final LockMode lockMode) {
		switch (lockMode) {
		case FOR_UPDATE:
			return "FOR UPDATE";
		default:
		case NONE:
			return "";
		}
	}

	@Override
	public <B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelect(final SQLQueryable<T> instance, final String[] whereColumns, final boolean limit, final boolean offset) {

		final StringBuilder sql = new StringBuilder("SELECT * FROM ");
		sql.append(instance.getStructure().getQualifiedName());

		boolean firstWhere = true;
		if (whereColumns != null) {
			for (final String column : whereColumns) {
				if (column == null) {
					continue;
				}

				if (firstWhere) {
					sql.append(" WHERE ");
					firstWhere = false;
				} else {
					sql.append(" AND ");
				}

				sql.append(this.qualifiedName(column)).append(" = ?");
			}
		}

		if (limit) {
			sql.append(" LIMIT ?");
		}

		if (offset) {
			sql.append(" OFFSET ?");
		}

		sql.append(';');
		return sql.toString();
	}

	@Override
	public <B extends SQLQueryable<T>, T extends DatabaseEntry> String safeSelect(
			final SQLQueryable<T> instance,
			final String[] columns,
			final String[] whereColumns,
			final boolean limit,
			final boolean offset) {

		final StringBuilder sql = new StringBuilder("SELECT ");

		boolean firstColumn = true;
		if (columns != null && columns.length > 0) {
			for (final String column : columns) {
				if (column == null) {
					continue;
				}

				if (!firstColumn) {
					sql.append(", ");
				}

				sql.append(this.qualifiedName(column));
				firstColumn = false;
			}
		}

		if (firstColumn) {
			sql.append('*');
		}

		sql.append(" FROM ").append(instance.getStructure().getQualifiedName());

		boolean firstWhere = true;
		if (whereColumns != null) {
			for (final String column : whereColumns) {
				if (column == null) {
					continue;
				}

				if (firstWhere) {
					sql.append(" WHERE ");
					firstWhere = false;
				} else {
					sql.append(" AND ");
				}

				sql.append(this.qualifiedName(column)).append(" = ?");
			}
		}

		if (limit) {
			sql.append(" LIMIT ?");
		}

		if (offset) {
			sql.append(" OFFSET ?");
		}

		sql.append(';');
		return sql.toString();
	}

	@Override
	public <B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelectCountUniqueCollision(final B instance, final String[][] uniqueKeys, final boolean[][] nullable) {
		return String.format("SELECT count(*) AS %s FROM %s WHERE %s;",
				this.qualifiedName("count"),
				instance.getStructure().getQualifiedName(),
				IntStream.range(0, uniqueKeys.length).mapToObj(i -> IntStream.range(0, uniqueKeys[i].length).mapToObj(j -> {
					final String column = this.qualifiedName(uniqueKeys[i][j]);

					return nullable[i][j] ? "(" + column + " = ? OR (" + column + " IS NULL AND ? IS NULL))" : column + " = ?";
				}).collect(Collectors.joining(" AND ", "(", ")"))).collect(Collectors.joining(" OR ")));
	}

	@Override
	public <B extends SQLQueryable<T>, T extends DatabaseEntry> String
			safeSelectUniqueCollision(final B instance, final String[][] uniqueKeys, final boolean[][] nullable) {
		return String.format("SELECT * FROM %s WHERE %s;",
				instance.getStructure().getQualifiedName(),
				IntStream.range(0, uniqueKeys.length).mapToObj(i -> IntStream.range(0, uniqueKeys[i].length).mapToObj(j -> {
					final String column = this.qualifiedName(uniqueKeys[i][j]);

					return nullable[i][j] ? "(" + column + " = ? OR (" + column + " IS NULL AND ? IS NULL))" : column + " = ?";
				}).collect(Collectors.joining(" AND ", "(", ")"))).collect(Collectors.joining(" OR ")));
	}

	@Override
	public <B extends AbstractDBTable<T>, T extends DatabaseEntry> String
			safeUpdate(final B table, final String[] setColumns, final String[] whereColumns) {
		return String.format("UPDATE %s SET %s WHERE %s;",
				table.getStructure().getQualifiedName(),
				Arrays.stream(setColumns).map(c -> this.qualifiedName(c) + " = ?").collect(Collectors.joining(", ")),
				Arrays.stream(whereColumns).map(c -> this.qualifiedName(c) + " = ?").collect(Collectors.joining(" AND ")));
	}

	@Override
	public <B extends AbstractDBTable<T>, T extends DatabaseEntry> String
			safeUpdateExpr(final B table, final String[] setColumns, final String[] whereColumns) {
		return String.format("UPDATE %s SET %s WHERE %s;",
				table.getStructure().getQualifiedName(),
				Arrays.stream(setColumns).collect(Collectors.joining(", ")),
				Arrays.stream(whereColumns).map(c -> this.qualifiedName(c) + " = ?").collect(Collectors.joining(" AND ")));
	}

	protected void appendWhereGroupOrder(
			final StringBuilder sql,
			final String condition,
			final String[] groupBy,
			final ViewOrderStructure[] orderBy) {
		if (condition != null && !condition.trim().isEmpty()) {
			sql.append("\nWHERE \n\t").append(condition);
		}

		if (groupBy != null && groupBy.length != 0) {
			sql.append("\nGROUP BY \n\t").append(Arrays.stream(groupBy).map(this::qualifiedName).collect(Collectors.joining(", ")));
		}

		if (orderBy != null && orderBy.length != 0) {
			sql.append("\nORDER BY \n\t")
					.append(Arrays.stream(orderBy)
							.map(o -> this.qualifiedName(o.getExpression()) + " " + o.getType())
							.collect(Collectors.joining(", ")));
		}
	}

	protected String buildAlias(final ViewColumnStructure column) {
		if (column.getAlias() != null) {
			return " AS " + this.qualifiedName(column.getAlias());
		}
		if (column.getName() == null || "*".equals(column.getName())) {
			return "";
		}
		return " AS " + column.getName();
	}

	protected String buildColumn(final TableStructure table, final ColumnData column, final boolean inlinePrimaryKey) {
		if (column.isGenerated()) {
			return this.buildGeneratedColumn(column);
		}

		final StringBuilder sb = new StringBuilder();
		final String typeSQL = inlinePrimaryKey && this.supports(DbmsCapability.INLINE_PRIMARY_KEY_AUTOINCREMENT) ? "INTEGER"
				: column.getType().getEncodingType().build();
		sb.append(column.getLocalQualifiedName()).append(" ").append(typeSQL);

		if (inlinePrimaryKey) {
			sb.append(" PRIMARY KEY AUTOINCREMENT");
		} else if (column.isAutoIncrement() && this.supports(DbmsCapability.COLUMN_AUTO_INCREMENT)) {
			sb.append(" AUTO_INCREMENT");
		} else if (column.isAutoIncrement() && this.supports(DbmsCapability.INLINE_PRIMARY_KEY_AUTOINCREMENT)) {
			throw new IllegalArgumentException("Inline AUTOINCREMENT requires one INTEGER PRIMARY KEY column: " + column.getLocalName());
		}

		if (!column.isNullable() && !inlinePrimaryKey) {
			sb.append(" NOT NULL");
		}

		if (column.hasDefaultValue()) {
			sb.append(" DEFAULT (").append(column.getStringHint(DefaultColumnHints.DEFAULT_VALUE)).append(")");
		}

		if (this.supports(DbmsCapability.COLUMN_ON_UPDATE) && column.hasOnUpdate()) {
			sb.append(" ON UPDATE ").append(column.getStringHint(DefaultColumnHints.ON_UPDATE));
		}

		return sb.toString();
	}

	protected String buildColumnSQL(final UnionTableStructure table, final ViewColumnStructure column) {
		final String source = column.getName() == null ? column.getFunc()
				: table.getQualifiedName() + "." + ("*".equals(column.getName()) ? "*" : column.getName());

		return source + this.buildAlias(column);
	}

	protected String buildColumnSQL(final ViewColumnStructure column) {
		final String source = column.getName() == null ? column.getFunc()
				: "*".equals(column.getName()) ? "*"
				: column.getName();
		return source + this.buildAlias(column);
	}

	protected String buildColumnSQL(final ViewTableStructure table, final ViewColumnStructure column) {
		String source;
		if (column.getName() == null) {
			source = column.getFunc();
		} else {
			if (table.getAlias() != null) {
				source = table.getAlias();
			} else {
				source = table.getQualifiedName();
			}

			if ("*".equals(column.getName())) {
				source += ".*";
			} else {
				source += "." + this.qualifiedName(column.getName());
			}
		}

		return source + this.buildAlias(column);
	}

	protected String buildConstraint(final ConstraintData constraint) {
		if (constraint instanceof PrimaryKeyData) {
			final PrimaryKeyData pk = (PrimaryKeyData) constraint;
			return "CONSTRAINT " + this.qualifiedName(pk.getName()) + " PRIMARY KEY (" + this.escapeList(pk.getColumns()) + ")";
		}
		if (constraint instanceof UniqueData) {
			final UniqueData unique = (UniqueData) constraint;
			return "CONSTRAINT " + this.qualifiedName(unique.getName()) + " UNIQUE (" + this.escapeList(unique.getColumns()) + ")";
		}
		if (constraint instanceof ForeignKeyData) {
			return this.buildForeignKey((ForeignKeyData) constraint);
		}
		if (constraint instanceof CheckData) {
			final CheckData check = (CheckData) constraint;
			return "CONSTRAINT " + this.qualifiedName(check.getName()) + " CHECK (" + check.getExpression() + ")";
		}
		if (constraint instanceof IndexData) {
			final IndexData unique = (IndexData) constraint;
			return "INDEX " + this.qualifiedName(unique.getName()) + " (" + this.escapeList(unique.getColumns()) + ")";
		}
		throw new UnsupportedOperationException("Unknown constraint type: " + constraint.getClass().getName());
	}

	protected String buildForeignKey(final ForeignKeyData fk) {
		final StringBuilder sb = new StringBuilder();
		sb.append("CONSTRAINT ")
				.append(this.qualifiedName(fk.getName()))
				.append(" FOREIGN KEY (")
				.append(this.escapeList(fk.getColumns()))
				.append(") REFERENCES ")
				.append(fk.getResolvedName().getQualifiedName())
				.append(" (")
				.append(this.escapeList(fk.getReferencedColumns()))
				.append(")");

		if (fk.getOnDeleteAction() != null && fk.getOnDeleteAction() != OnAction.NO_ACTION) {
			sb.append(" ON DELETE ").append(fk.getOnDeleteAction());
		}

		if (fk.getOnUpdateAction() != null && fk.getOnUpdateAction() != OnAction.NO_ACTION) {
			sb.append(" ON UPDATE ").append(fk.getOnUpdateAction());
		}

		if (this.supports(DbmsCapability.DEFERRABLE_FOREIGN_KEY)) {
			sb.append(" ").append(this.buildDeferrableForeignKey(fk.getDeferMode()));
		}

		return sb.toString();
	}

	protected abstract String buildDeferrableForeignKey(DeferMode deferMode);

	protected String buildGeneratedColumn(final ColumnData column) {
		final StringBuilder sb = new StringBuilder();
		sb.append(column.getLocalQualifiedName()).append(" ").append(column.getType().getEncodingType().build());
		sb.append(" GENERATED ALWAYS AS (")
				.append(column.getStringHint(DefaultColumnHints.GENERATED_VALUE))
				.append(") ")
				.append(column.<Generated.Type>getHint(DefaultColumnHints.GENERATED_STORAGE_TYPE).name());
		if (!column.isNullable() && this.supports(DbmsCapability.GENERATED_COLUMN_NOT_NULL)) {
			sb.append(" NOT NULL");
		}
		return sb.toString();
	}

	protected String buildSelectBody(final ViewStructure view) {
		final StringBuilder sql = new StringBuilder();

		sql.append("SELECT");
		if (view.isDistinct()) {
			sql.append(" DISTINCT");
		}
		sql.append("\n");

		sql.append(PCUtils.leftPadLine(Arrays.stream(view.getTables())
				.flatMap(t -> t.getColumns().stream().map(c -> this.buildColumnSQL(t, c)))
				.collect(Collectors.joining(", \n")), "\t")).append("\n");

		final ViewTableStructure mainTable = view.getMainTable();

		if (mainTable.getJoinType() == Table.Type.MAIN_UNION || mainTable.getJoinType() == Table.Type.MAIN_UNION_ALL) {
			sql.append("FROM (\n");
			sql.append(
					PCUtils.leftPadLine(
							Arrays.stream(view.getUnionTables())
									.map(this::buildUnionSQL)
									.collect(Collectors
											.joining(mainTable.getJoinType() == Table.Type.MAIN_UNION ? "UNION \n" : "UNION ALL \n")),
							"\t"));
			sql.append("\n)");

			if (mainTable.getAlias() != null) {
				sql.append(" AS ").append(this.qualifiedName(mainTable.getAlias()));
			}
		} else {
			sql.append("FROM \n\t").append(mainTable.getQualifiedName());

			if (mainTable.getAlias() != null) {
				sql.append(" AS ").append(this.qualifiedName(mainTable.getAlias()));
			}

			for (final ViewTableStructure join : view.getJoinTables()) {
				sql.append("\n").append(this.joinKeyword(join.getJoinType())).append(" ").append(join.getQualifiedName());

				if (join.getAlias() != null) {
					sql.append(" AS ").append(join.getAlias());
				}

				sql.append(" ON ").append(join.getOn());
			}
		}

		this.appendWhereGroupOrder(sql, view.getCondition(), view.getGroupBy(), view.getOrderBy());

		return sql.toString();
	}

	protected String buildUnionSQL(final UnionTableStructure table) {
		return "SELECT \n\t" + table.getColumns().stream().map(c -> this.buildColumnSQL(table, c)).collect(Collectors.joining(", \n\t"))
				+ "\nFROM \n\t" + table.getQualifiedName() + "\n";
	}

	protected String buildWithSQL(final ViewCommonTableExpressionStructure with) {
		final StringBuilder sql = new StringBuilder();

		sql.append("SELECT\n");
		sql.append(
				PCUtils.leftPadLine(Arrays.stream(with.getColumns()).map(this::buildColumnSQL).collect(Collectors.joining(", \n")), "\t"))
				.append("\n");

		final ViewTableStructure mainTable = with.getMainTable();

		sql.append("FROM \n\t");
		sql.append(mainTable.getQualifiedName());

		if (mainTable.getAlias() != null) {
			sql.append(" AS ").append(this.qualifiedName(mainTable.getAlias()));
		}

		for (final ViewTableStructure join : with.getJoinTables()) {
			sql.append("\n").append(this.joinKeyword(join.getJoinType())).append(" ").append(join.getQualifiedName());

			if (join.getAlias() != null) {
				sql.append(" AS ").append(this.qualifiedName(join.getAlias()));
			}

			sql.append(" ON ").append(join.getOn());
		}

		this.appendWhereGroupOrder(sql, with.getCondition(), with.getGroupBy(), with.getOrderBy());

		return sql.toString();
	}

	protected abstract String escapeEnd();

	protected String escapeList(final String[] columns) {
		return Arrays.stream(columns).map(this::qualifiedName).collect(Collectors.joining(", "));
	}

	protected String escapeList(final ColumnData[] columns) {
		return Arrays.stream(columns).map(ColumnData::getLocalQualifiedName).collect(Collectors.joining(", "));
	}

	protected abstract String escapeStart();

	protected ColumnData findInlinePrimaryKey(final TableStructure table) {
		if (!this.supports(DbmsCapability.INLINE_PRIMARY_KEY_AUTOINCREMENT) || table.getColumns() == null
				|| table.getConstraints() == null) {
			return null;
		}

		for (final ColumnData col : table.getColumns()) {
			if (!col.isAutoIncrement()) {
				continue;
			}
			for (final ConstraintData constraint : table.getConstraints()) {
				if (constraint instanceof PrimaryKeyData) {
					final ColumnData[] columns = ((PrimaryKeyData) constraint).getColumns();
					if (columns.length == 1 && columns[0].getLocalName().equals(col.getLocalName())) {
						return col;
					}
				}
			}
			throw new IllegalArgumentException("Inline AUTOINCREMENT requires one INTEGER PRIMARY KEY column: " + col.getLocalName());
		}

		return null;
	}

	@Override
	public final Map<DbmsCapability, Boolean> getCapabilities() {
		return Collections.unmodifiableMap(this.capabilities);
	}

	protected String joinKeyword(final Table.Type joinType) {
		if (joinType == Table.Type.MAIN || joinType == Table.Type.MAIN_UNION || joinType == Table.Type.MAIN_UNION_ALL) {
			throw new IllegalArgumentException("Main join type cannot be used as a join table: " + joinType);
		}
		return joinType.name() + " JOIN";
	}

	protected final void setCapability(final DbmsCapability capability, final boolean supported) {
		this.capabilities.put(capability, supported);
	}

}
