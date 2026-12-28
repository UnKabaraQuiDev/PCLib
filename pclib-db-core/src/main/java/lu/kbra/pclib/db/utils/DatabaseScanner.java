package lu.kbra.pclib.db.utils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import lu.kbra.pclib.PCUtils;
import lu.kbra.pclib.datastructure.tree.dependency.DependencyResolver;
import lu.kbra.pclib.datastructure.tree.dependency.DependencyTree;
import lu.kbra.pclib.datastructure.tuple.MutablePair;
import lu.kbra.pclib.datastructure.tuple.Pair;
import lu.kbra.pclib.datastructure.tuple.ReadOnlyPair;
import lu.kbra.pclib.datastructure.tuple.Triplet;
import lu.kbra.pclib.datastructure.tuple.Tuples;
import lu.kbra.pclib.db.annotations.entry.Check;
import lu.kbra.pclib.db.annotations.entry.Column;
import lu.kbra.pclib.db.annotations.entry.DefaultValue;
import lu.kbra.pclib.db.annotations.entry.ForeignKey;
import lu.kbra.pclib.db.annotations.entry.ForeignKey.DeferMode;
import lu.kbra.pclib.db.annotations.entry.PrimaryKey;
import lu.kbra.pclib.db.annotations.view.OrderBy;
import lu.kbra.pclib.db.annotations.view.Table;
import lu.kbra.pclib.db.base.Database;
import lu.kbra.pclib.db.domain.Qualified;
import lu.kbra.pclib.db.domain.column.ColumnData;
import lu.kbra.pclib.db.domain.column.meta.DefaultColumnHints;
import lu.kbra.pclib.db.domain.column.type.ColumnType;
import lu.kbra.pclib.db.domain.db.meta.DefaultDatabaseHints;
import lu.kbra.pclib.db.domain.dialect.SQLStructureVisitor;
import lu.kbra.pclib.db.domain.table.CheckData;
import lu.kbra.pclib.db.domain.table.ConstraintData;
import lu.kbra.pclib.db.domain.table.DatabaseStructure;
import lu.kbra.pclib.db.domain.table.DefaultQueryHints;
import lu.kbra.pclib.db.domain.table.ForeignKeyData;
import lu.kbra.pclib.db.domain.table.ForeignKeyData.OnAction;
import lu.kbra.pclib.db.domain.table.IndexData;
import lu.kbra.pclib.db.domain.table.PrimaryKeyData;
import lu.kbra.pclib.db.domain.table.SQLQueryableStructure;
import lu.kbra.pclib.db.domain.table.StructureName;
import lu.kbra.pclib.db.domain.table.TableStructure;
import lu.kbra.pclib.db.domain.table.TableStructure.State;
import lu.kbra.pclib.db.domain.table.TreeStringConvertible;
import lu.kbra.pclib.db.domain.table.UniqueData;
import lu.kbra.pclib.db.domain.table.meta.DefaultQueryableHints;
import lu.kbra.pclib.db.domain.view.UnionTableStructure;
import lu.kbra.pclib.db.domain.view.ViewColumnStructure;
import lu.kbra.pclib.db.domain.view.ViewCommonTableExpressionStructure;
import lu.kbra.pclib.db.domain.view.ViewOrderStructure;
import lu.kbra.pclib.db.domain.view.ViewStructure;
import lu.kbra.pclib.db.domain.view.ViewTableStructure;
import lu.kbra.pclib.db.exception.InternalDBException;
import lu.kbra.pclib.db.exception.InvalidColumnTypeException;
import lu.kbra.pclib.db.exception.InvalidPlaceholderException;
import lu.kbra.pclib.db.exception.NoDefaultValueException;
import lu.kbra.pclib.db.exception.ScanFailedException;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.impl.DatabaseEntry.ReadOnlyDatabaseEntry;
import lu.kbra.pclib.db.impl.HintsOwner;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.impl.SQLQueryableDependencyOwner.SQLQueryableDependency;
import lu.kbra.pclib.db.query.ParamFunction;
import lu.kbra.pclib.db.table.AbstractDBTable;
import lu.kbra.pclib.db.utils.impl.DatabaseEntryUtils;
import lu.kbra.pclib.db.utils.impl.DatabaseEntryUtilsOptionsOwner;
import lu.kbra.pclib.db.utils.impl.ProxyDatabaseEntryUtils;
import lu.kbra.pclib.db.utils.impl.QueryFunctionProvider;
import lu.kbra.pclib.db.utils.impl.StorageBinding;
import lu.kbra.pclib.db.view.AbstractDBView;

import lombok.Data;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
public class DatabaseScanner implements TreeStringConvertible {

	@Data
	private static final class FkParams {

		private final Set<ColumnData> columns = new LinkedHashSet<>();
		private String name;
		private OnAction onDelete;
		private OnAction onUpdate;
		private DeferMode deferMode;

	}

	@Getter
	@RequiredArgsConstructor
	private static final class ForScanQueryable {

		private final SQLQueryable<?> queryable;
		private final Map<String, Object> queryableHints;
		private final Map<String, Object> entryHints;

		@Override
		public synchronized String toString() {
			return this.queryable.getClass().getName();
		}

	}

	@Data
	@RequiredArgsConstructor
	private static final class JoinPath {

		private final @Qualified String leftAlias;
		private final @Qualified String[] leftColumns;
		private final @Qualified String rightAlias;
		private final @Qualified String[] rightColumns;

		@Override
		public synchronized String toString() {
			return this.toOnClause();
		}

		private String toOnClause() {
			if (this.leftColumns.length != this.rightColumns.length) {
				throw new IllegalStateException("Mismatched join column count.");
			}

			final List<String> parts = new ArrayList<>();
			for (int i = 0; i < this.leftColumns.length; i++) {
				parts.add(this.leftAlias + "." + this.leftColumns[i] + " = " + this.rightAlias + "." + this.rightColumns[i]);
			}
			return String.join(" AND ", parts);
		}

	}

	private final Database database;
	private final DatabaseEntryUtils databaseEntryUtils;
	private final List<ForScanQueryable> forScan = new ArrayList<>();
	@Getter
	private final Map<Class<? extends SQLQueryable<?>>, List<SQLQueryable<?>>> scanned = new HashMap<>();
	private final Map<String, Object> baseHints;
	private final HintScanner hintScanner;
	private DependencyTree<? extends SQLQueryable<?>, SQLQueryableDependency> dependencyTree;

	public DatabaseScanner(final Database database) {
		this(database, null);
	}

	public DatabaseScanner(final Database database, final Map<String, Object> hints) {
		this.database = database;
		this.baseHints = hints == null ? new HashMap<>() : hints;
		if (database.getCustomHints() != null) {
			this.baseHints.putAll(database.getCustomHints());
		}
		this.databaseEntryUtils = database.getDatabaseEntryUtils();
		this.hintScanner = this.databaseEntryUtils.getHintScanner();
	}

	public synchronized <B extends SQLQueryable<T>, T extends DatabaseEntry> DatabaseScanner register(final B instance) {
		this.forScan.add(new ForScanQueryable(instance, null, null));
		return this;
	}

	public synchronized <B extends SQLQueryable<T>, T extends DatabaseEntry> DatabaseScanner
			register(final B instance, final Map<String, Object> queryableHints, final Map<String, Object> entryHints) {
		this.forScan.add(new ForScanQueryable(instance, queryableHints, entryHints));
		return this;
	}

	public synchronized void doScan() {
		final DatabaseStructure structure;
		if (this.database.getStructure() == null) {
			final String name = (String) this.baseHints.computeIfAbsent(DefaultDatabaseHints.NAME_OVERRIDE, k -> {
				throw new IllegalStateException("Database has no name.");
			});
			final @Qualified String queryableName = this.databaseEntryUtils.getStructureVisitor().qualifiedName(name);
			structure = new DatabaseStructure(name, queryableName, this.baseHints, null);
			this.database.setDatabaseStructure(structure);
		} else {
			structure = this.database.getStructure();
		}

		this.scanSelfStructure();

		// we need to partially update the DatabaseStructure because DatabaseEntryUtils#resolveSQLQualifiers
		// requires it
		this.scanned.values().forEach(t -> t.forEach(f -> {
			final SQLQueryableStructure q = f.getStructure();
			if (q instanceof TableStructure) {
				structure.getTableStructures().add((TableStructure) q);
			} else if (q instanceof ViewStructure) {
				structure.getViewStructures().add((ViewStructure) q);
			} else {
				throw new IllegalArgumentException("Unknown DBStructure type: " + t.getClass());
			}
		}));

		this.scanLinks();
		this.resolveCreateStatements();

		this.dependencyTree = new DependencyResolver<>(
				this.forScan.stream().map(ForScanQueryable::getQueryable).collect(Collectors.toList()),
				c -> c.getStructure().getDependencies(),
				c -> c.getStructure().getKey()).getTree();

		structure.setDependencyTree(this.dependencyTree);

		if (this.databaseEntryUtils instanceof ProxyDatabaseEntryUtils) {
			this.initQueries((ProxyDatabaseEntryUtils) this.databaseEntryUtils);
			this.forScan.stream()
					.map(ForScanQueryable::getQueryable)
					.collect(Collectors.toList())
					.forEach(instance -> instance.getDatabaseEntryUtils().initializeQueryable(instance));
		}
		this.forScan.stream()
				.map(ForScanQueryable::getQueryable)
				.map(SQLQueryable::getStructure)
				.filter(TableStructure.class::isInstance)
				.map(TableStructure.class::cast)
				.forEach(table -> table.setState(State.READY));
	}

	private void initQueries(final ProxyDatabaseEntryUtils proxyDatabaseEntryUtils) {
		final QueryFunctionProvider queryFunctionProvider = proxyDatabaseEntryUtils.getQueryFunctionProvider();

		this.scanned.values().stream().flatMap(List::stream).forEach(instance -> {
			final SQLQueryableStructure structure = instance.getStructure();
			final Class<?> targetClass = structure.getTargetClass();
//			if (targetClass.isInterface()) {
//				return;
//			}

			// fill in target fields
			for (final Field field : PCUtils.getAllFields(targetClass)) {
				final Map<String, Object> hints = this.databaseEntryUtils.getHintScanner().computeQueryHints(field);
				String queryMethodName = HintsOwner.getStringHint(hints, DefaultQueryHints.QUERY_METHOD_NAME);
				if ("*".equals(queryMethodName)) {
					queryMethodName = field.getName();
				}
				if (queryMethodName == null) {
					continue;
				}

				final Method targetMethod;
				try {
					targetMethod = PCUtils.getMethodByName(targetClass, queryMethodName);
				} catch (final NoSuchMethodException e) {
					throw new InternalDBException("Couldn't find method named: " + queryMethodName + " on: " + instance);
				}

				final ParamFunction method = queryFunctionProvider.buildMethodQueryFunction(instance, targetMethod);
				try {
					field.setAccessible(true);
					field.set(instance, method);
				} catch (IllegalArgumentException | IllegalAccessException e) {
					throw new InternalDBException("Couldn't access field: " + field + " on: " + instance);
				}
			}

			// fill in fields from methods
			for (final Method method : PCUtils.getAllMethods(targetClass)) {
				final Map<String, Object> hints = this.databaseEntryUtils.getHintScanner().computeQueryHints(method);
				String queryFieldName = HintsOwner.getStringHint(hints, DefaultQueryHints.QUERY_FIELD_NAME);
				if ("*".equals(queryFieldName)) {
					queryFieldName = method.getName();
				}
				if (queryFieldName == null) {
					continue;
				}

				final Field targetField;
				try {
					targetField = targetClass.getDeclaredField(queryFieldName);
				} catch (final NoSuchFieldException e) {
					throw new InternalDBException("Couldn't find field named: " + queryFieldName + " on: " + instance);
				}

				final ParamFunction proxy = queryFunctionProvider.buildMethodQueryFunction(instance, method);
				try {
					targetField.setAccessible(true);
					targetField.set(instance, proxy);
				} catch (IllegalArgumentException | IllegalAccessException e) {
					throw new InternalDBException("Couldn't access field: " + method + " on: " + instance);
				}
			}

			// call other consumers
			if (!structure.getBooleanHint(DefaultQueryHints.SHOULD_RESOLVE_QUERIES, true)
					|| !structure.hasHint(DefaultQueryHints.TO_RESOLVE_QUERIES)) {
				return;
			}
			for (final Map<String, Object> map : structure.<List<Map<String, Object>>>getHint(DefaultQueryHints.TO_RESOLVE_QUERIES)) {
				final Method configuredMethod = HintsOwner.getHint(map, DefaultQueryHints.QUERY_METHOD_OBJECT);
				final Class<?> configuredClass = HintsOwner.getHint(map, DefaultQueryHints.QUERY_METHOD_CLASS);
				final String queryMethodName = HintsOwner.getStringHint(map, DefaultQueryHints.QUERY_METHOD_NAME);

				final Consumer<Function<Object[], Object>> consumer = HintsOwner.getHint(map, DefaultQueryHints.QUERY_METHOD_CONSUMER);

				if (consumer == null) {
					throw new InternalDBException("No consumer registered for query: " + queryMethodName + " on: " + instance);
				}

				final Method targetMethod;
				if (configuredMethod != null) {
					targetMethod = configuredMethod;
				} else {
					if (queryMethodName == null || "*".equals(queryMethodName) || queryMethodName.trim().isEmpty()) {
						throw new InternalDBException("Invalid method named: " + queryMethodName + " on: " + instance);
					}

					final Class<?> lookupClass = configuredClass != null ? configuredClass : targetClass;

					try {
						targetMethod = PCUtils.getMethodByName(lookupClass, queryMethodName);
					} catch (final NoSuchMethodException e) {
						throw new InternalDBException("Couldn't find method named: " + queryMethodName + " on: " + lookupClass.getName());
					}
				}

				final ParamFunction method = queryFunctionProvider.buildMethodQueryFunction(instance, targetMethod);
				consumer.accept(method);
			}

		});
	}

	private void scanSelfStructure() {
		final Map<String, Object> dbHints = this.database.getCustomHints();
		for (final ForScanQueryable forScanQueryable : this.forScan) {

			final SQLQueryable<?> instance = forScanQueryable.getQueryable();

			// Merge hints in order:
			// DB > Entry > Queryable > Custom
			final Map<String, Object> customHints = new HashMap<>();
			if (dbHints != null) {
				customHints.putAll(dbHints);
			}
			// actually custom hints
			if (forScanQueryable.getEntryHints() != null) {
				customHints.putAll(forScanQueryable.getEntryHints());
			}
			if (forScanQueryable.getQueryableHints() != null) {
				customHints.putAll(forScanQueryable.getQueryableHints());
			}

			final Class<? extends SQLQueryable<?>> tableClazz = (Class<? extends SQLQueryable<?>>) (customHints.containsKey(
					DefaultQueryableHints.TARGET_CLASS) ? customHints.get(DefaultQueryableHints.TARGET_CLASS) : instance.getClass());

			this.scanned.computeIfAbsent(tableClazz, k -> new ArrayList<>(1)).add(instance);

			if (instance.getStructure() != null) {
				continue;
			}

			try {
				if (instance instanceof AbstractDBTable<?>) {

					this.scanSelfTableStructure((AbstractDBTable<?>) instance,
							customHints,
							(Class<? extends AbstractDBTable<?>>) tableClazz.asSubclass(AbstractDBTable.class));

				} else if (instance instanceof AbstractDBView<?>) {

					final ViewStructure viewStructure = this.scanSelfViewStructure((AbstractDBView<?>) instance,
							customHints,
							(Class<? extends AbstractDBView<?>>) tableClazz.asSubclass(AbstractDBView.class));
					((AbstractDBView<?>) instance).setViewStructure(viewStructure);

				} else {
					throw new IllegalArgumentException("Unknown SQLQueryable type: " + instance);
				}

				if (!this.databaseEntryUtils.isLazyConstructorScan()) {
					this.databaseEntryUtils.getEntryInstanceProvider().cacheInstanceFactories(instance);
				}

			} catch (final Exception e) {
				throw new ScanFailedException(
						"Exception when scanning queryable: " + instance.getClass().getName()
								+ instance.getCustomHints().get(DefaultQueryableHints.NAME_OVERRIDE) + "')'s inner structure.",
						e);
			}
		}
	}

	private void resolveCreateStatements() {
		for (final ForScanQueryable forScanQueryable : this.forScan) {
			final SQLQueryable<?> instance = forScanQueryable.getQueryable();
			if (!(instance instanceof AbstractDBTable<?>)) {
				continue;
			}
			final SQLQueryableStructure structure = instance.getStructure();
			if (!structure.hasHint(DefaultQueryableHints.CREATE)) {
				continue;
			}
			final List<Map<String, Object>> resolved = new ArrayList<>();
			for (final Map<String, Object> hint : structure.<List<Map<String, Object>>>getHint(DefaultQueryableHints.CREATE)) {
				final String dbms = (String) hint.get(DefaultQueryableHints.CREATE_DBMS);
				if (dbms != null && !this.hintScanner.matchesDbmsQualifier(dbms)) {
					continue;
				}
				final Map<String, Object> copy = new LinkedHashMap<>(hint);
				for (final String key : Arrays.asList(DefaultQueryableHints.CREATE_BEFORE, DefaultQueryableHints.CREATE_AFTER)) {
					final String[] statements = (String[]) hint.get(key);
					if (statements != null) {
						copy.put(key,
								Arrays.stream(statements)
										.filter(sql -> !sql.trim().isEmpty())
										.map(sql -> this.databaseEntryUtils.resolveSQLQualifiers(instance, sql))
										.toArray(String[]::new));
					}
				}
				resolved.add(copy);
			}
			structure.getHints().put(DefaultQueryableHints.CREATE, resolved);
		}
	}

	private void scanLinks() {
		for (final ForScanQueryable forScanQueryable : this.forScan) {
			final SQLQueryable<?> instance = forScanQueryable.getQueryable();
			if (instance.getStructure().getBooleanHint(DefaultQueryableHints.SKIP_LINKS_SCAN)) {
				continue;
			}

			try {
				if (instance instanceof AbstractDBTable<?>) {
					this.scanTableLinks((AbstractDBTable<?>) instance);
				} else if (instance instanceof AbstractDBView<?>) {
					this.scanTableLinks(instance);
					this.scanViewLinks((AbstractDBView<?>) instance);
				} else {
					throw new IllegalArgumentException("Unknown SQLQueryable type: " + instance);
				}
			} catch (final Exception e) {
				throw new ScanFailedException("Exception when scanning links between queryables starting from: " + instance.getStructure(),
						e);
			}
		}

		this.resolveMissingJoinConditions(this.forScan.stream()
				.map(ForScanQueryable::getQueryable)
				.filter(AbstractDBView.class::isInstance)
				.map(AbstractDBView.class::cast)
				.map(AbstractDBView::getStructure)
				.flatMap(c -> Arrays.stream(c.getTables()))
				.collect(Collectors.toList()));
	}

	public synchronized void resolveMissingJoinConditions(final List<ViewTableStructure> tables) {
		if (tables.size() <= 1) {
			return;
		}

		final List<ViewTableStructure> resolved = new ArrayList<>();

		for (final ViewTableStructure table : tables) {
			if (table.getJoinType() == Table.Type.MAIN || table.getJoinType() == Table.Type.MAIN_UNION
					|| table.getJoinType() == Table.Type.MAIN_UNION_ALL) {
				resolved.add(table);
				continue;
			}
		}

		for (final ViewTableStructure table : tables) {
			if (table.getJoinType() == Table.Type.MAIN || table.getJoinType() == Table.Type.MAIN_UNION
					|| table.getJoinType() == Table.Type.MAIN_UNION_ALL) {
				continue;
			}

			if (table.getOn() == null || table.getOn().trim().isEmpty()) {
				table.setOn(this.resolveJoinCondition(table, resolved));
			}

			resolved.add(table);
		}
	}

	private String resolveJoinCondition(final ViewTableStructure joinTable, final List<ViewTableStructure> candidates) {
		final List<JoinPath> matches = new ArrayList<>();

		for (final ViewTableStructure candidate : candidates) {
			matches.addAll(this.findJoinPaths(candidate, joinTable));
		}

		if (matches.isEmpty()) {
			throw new IllegalArgumentException("Could not resolve join condition for table '" + joinTable.getResolvedName().getName()
					+ "' (" + joinTable.getQualifiedName() + ", " + joinTable.getForeignClass() + ") -> (["
					+ candidates.stream()
							.map(c -> c.getForeignName() + " (" + c.getQualifiedName() + ", " + c.getForeignClass() + ")")
							.collect(Collectors.joining(","))
					+ "]). No foreign key path found to previously declared tables.");
		}

		if (matches.size() > 1) {
			throw new IllegalArgumentException("Could not resolve join condition for table '" + joinTable.getResolvedName().getName()
					+ "' (" + joinTable.getQualifiedName() + ", " + joinTable.getForeignClass() + ") -> (["
					+ candidates.stream()
							.map(c -> c.getForeignName() + " (" + c.getQualifiedName() + ", " + c.getForeignClass() + ")")
							.collect(Collectors.joining(","))
					+ "]). Multiple join paths found: " + matches.stream().map(JoinPath::toString).collect(Collectors.joining(", "))
					+ ". Please specify 'on' explicitly.");
		}

		return matches.get(0).toOnClause();
	}

	private List<JoinPath> findJoinPaths(final ViewTableStructure left, final ViewTableStructure right) {
		final List<JoinPath> paths = new ArrayList<>();

		Objects.requireNonNull(left.getForeignClass(),
				"Left ViewTable has no class type, cannot check for foreign constraints (" + left.getForeignName() + ", "
						+ left.getResolvedName().getName() + ").");
		Objects.requireNonNull(right.getForeignClass(),
				"Right ViewTable has no class type, cannot check for foreign constraints (" + right.getForeignName() + ", "
						+ right.getResolvedName().getName() + ").");

		final SQLQueryableStructure leftStructure = this.getStructureFor(left.getForeignClass(), left.getForeignName());
		final SQLQueryableStructure rightStructure = this.getStructureFor(right.getForeignClass(), right.getForeignName());

		if (leftStructure == null || rightStructure == null) {
			return paths;
		}

		final String leftTableName = leftStructure.getName();
		final String rightTableName = rightStructure.getName();

		final @Qualified String leftAlias = left.getAlias() == null || left.getAlias().trim().isEmpty()
				? left.getResolvedName().getQualifiedName()
				: left.getAlias();
		final @Qualified String rightAlias = right.getAlias() == null || right.getAlias().trim().isEmpty()
				? right.getResolvedName().getQualifiedName()
				: right.getAlias();

		final SQLStructureVisitor structureVisitor = this.databaseEntryUtils.getStructureVisitor();

		// left has FK to right
		for (final ForeignKeyData fk : this.getForeignKeys(leftStructure)) {
			if (rightTableName.equals(fk.getResolvedName().getName())) {
				paths.add(new JoinPath(leftAlias,
						Arrays.stream(fk.getColumns()).map(structureVisitor::qualifiedName).toArray(String[]::new),
						rightAlias,
						Arrays.stream(fk.getReferencedColumns()).map(structureVisitor::qualifiedName).toArray(String[]::new)));
			}
		}

		// right has FK to left
		for (final ForeignKeyData fk : this.getForeignKeys(rightStructure)) {
			if (leftTableName.equals(fk.getResolvedName().getName())) {
				paths.add(new JoinPath(leftAlias,
						Arrays.stream(fk.getReferencedColumns()).map(structureVisitor::qualifiedName).toArray(String[]::new),
						rightAlias,
						Arrays.stream(fk.getColumns()).map(structureVisitor::qualifiedName).toArray(String[]::new)));
			}
		}

		return paths;
	}

	public synchronized List<ForeignKeyData> getForeignKeys(final SQLQueryableStructure structure) {
		if (!(structure instanceof TableStructure)) {
			return Collections.emptyList();
		}

		final TableStructure tableStructure = (TableStructure) structure;

		if (tableStructure.getConstraints() == null) {
			return Collections.emptyList();
		}

		return Arrays.stream(tableStructure.getConstraints())
				.filter(ForeignKeyData.class::isInstance)
				.map(ForeignKeyData.class::cast)
				.collect(Collectors.toList());
	}

	public synchronized <T extends DatabaseEntry> void scanTableLinks(final SQLQueryable<T> instance) {
		final SQLQueryableStructure tableStructure = instance.getStructure();
		final String constraintId = this.normalizeTableId(Objects.toString(tableStructure.getTableId(), tableStructure.getName()));

		final List<ConstraintData> constraints = new LinkedList<>();
		final Set<ColumnData> primaryKeys = new LinkedHashSet<>();
		final Map<Integer, MutablePair<Set<ColumnData>, String>> uniqueGroups = new LinkedHashMap<>();
		final Map<Integer, MutablePair<Set<ColumnData>, String>> indexGroups = new LinkedHashMap<>();
		final Set<Triplet<ColumnData, String, String>> checks = new HashSet<>();
		final Set<ColumnData> fkCandidates = new HashSet<>();
		final Map<Class<? extends SQLQueryable<?>>, Map<Integer, String>> fkExplicitName = new HashMap<>();
		final Map<ReadOnlyPair<String, Class<? extends SQLQueryable<?>>>, Map<Integer, FkParams>> foreignKeys = new LinkedHashMap<>();

		for (final ColumnData columnData : tableStructure.getColumns()) {
			final String columnName = columnData.getLocalName();
			final StorageBinding storageBinding = columnData.getStorageBinding();

			// PRIMARY KEY
			if (columnData.isPrimaryKey()) {
				primaryKeys.add(columnData);
			}

			// UNIQUE
			if (columnData.isUnique()) {
				for (final Map<String, Object> unique : columnData.<List<Map<String, Object>>>getHint(DefaultColumnHints.UNIQUE)) {
					final int group = (Integer) unique.get(DefaultColumnHints.UNIQUE_INDEX);
					final String name = (String) unique.get(DefaultColumnHints.UNIQUE_NAME);

					final MutablePair<Set<ColumnData>, String> pair = uniqueGroups.computeIfAbsent(group,
							k -> Tuples.mutable(new LinkedHashSet<>(), PCUtils.nullIfBlank(name)));
					pair.getKey().add(columnData);

					if (name == null || !name.trim().isEmpty()) {
						continue;
					}

					if (pair.getValue() != null && !pair.getValue().equals(name)) {
						throw new IllegalArgumentException(
								"Opposing names on index with id: " + group + "\n" + name + " <> " + pair.getValue());
					} else if (pair.getValue() == null) {
						pair.setValue(PCUtils.nullIfBlank(name));
					}
				}
			}

			// INDEX
			if (columnData.isIndexed()) {
				for (final Map<String, Object> index : columnData.<List<Map<String, Object>>>getHint(DefaultColumnHints.INDEX)) {
					final int group = (Integer) index.get(DefaultColumnHints.INDEX_INDEX);
					final String name = (String) index.get(DefaultColumnHints.INDEX_NAME);

					final MutablePair<Set<ColumnData>, String> pair = indexGroups.computeIfAbsent(group,
							k -> Tuples.mutable(new LinkedHashSet<>(), PCUtils.nullIfBlank(name)));
					pair.getKey().add(columnData);

					if (name == null || !name.trim().isEmpty()) {
						continue;
					}

					if (pair.getValue() != null && !pair.getValue().equals(name)) {
						throw new IllegalArgumentException(
								"Opposing names on index with id: " + group + "\n" + name + " <> " + pair.getValue());
					} else if (pair.getValue() == null) {
						pair.setValue(PCUtils.nullIfBlank(name));
					}
				}
			}

			// FOREIGN KEY
			if (columnData.isForeignKey()) {
				fkCandidates.add(columnData);

				if (columnData.hasHint(DefaultColumnHints.FOREIGN_KEY_TABLE_NAME)) {
					final Class<? extends SQLQueryable<?>> clazz = columnData.getHint(DefaultColumnHints.FOREIGN_KEY_TABLE);
					final int groupId = columnData.getHint(DefaultColumnHints.FOREIGN_KEY_GROUP_ID, 0);
					final String tableName = columnData.getHint(DefaultColumnHints.FOREIGN_KEY_TABLE_NAME);
					fkExplicitName.computeIfAbsent(clazz, k -> new HashMap<>())
							.merge(groupId,
									tableName,
									PCUtils.throwIfNotEqual((a, b) -> new IllegalArgumentException("Opposing table names for foreign key: "
											+ clazz + " with id: " + groupId + "\n" + a + " <> " + b)));
				}
			}

			// CHECK
			if (columnData.hasHint(DefaultColumnHints.CHECK)) {
				for (final Map<String, Object> forEach : columnData.<List<Map<String, Object>>>getHint(DefaultColumnHints.CHECK)) {
					checks.add(Tuples.readOnly(columnData,
							(String) forEach.get(DefaultColumnHints.CHECK_NAME),
							(String) forEach.get(DefaultColumnHints.CHECK_VALUE)));
				}
			}

			String defaultValue = this.computeDefaultValue(instance, columnData);
			if (DefaultValue.I_KNOW.equals(defaultValue) || DefaultValue.NONE.equals(defaultValue)) {
				defaultValue = null;
			} else if (defaultValue == null && !columnData.isNullable() && this.databaseEntryUtils.isForceDefaultValueOnNonNull()
					&& !columnData.isAutoIncrement()) {
				throw new NoDefaultValueException("Column: '" + columnName + "' defined by " + storageBinding
						+ " isn't nullable and defines no default value for '" + this.databaseEntryUtils.getDbmsQualifierName() + "'.\n"
						+ "Add @DefaultValue(DefaultValue.I_KNOW) on the field or class to disable this error locally or set the option '"
						+ DatabaseEntryUtilsOptionsOwner.FORCE_DEFAULT_VALUE_ON_NON_NULL_PROPERTY
						+ "' to false to disable this check globally, you'll need to make sure that this field actually has a value on insertion/update.",
						null,
						tableStructure);
			}
			if (defaultValue == null) {
				columnData.getHints().remove(DefaultColumnHints.DEFAULT_VALUE);
			} else {
				columnData.getHints().put(DefaultColumnHints.DEFAULT_VALUE, defaultValue);
			}

			if (columnData.hasInsertExpression()) {
				final String expression = this
						.computeExpression(instance, Optional.of(columnData), columnData.getStringHint(DefaultColumnHints.INSERT_EXPR));
				columnData.getHints().put(DefaultColumnHints.INSERT_EXPR, expression);
			}

			if (columnData.hasUpdateExpression()) {
				String updateExpr = columnData.getStringHint(DefaultColumnHints.UPDATE_EXPR);
				updateExpr = this.computeExpression(instance, Optional.of(columnData), updateExpr);
				columnData.getHints().put(DefaultColumnHints.UPDATE_EXPR, updateExpr);
			}
		}

		// do the fks after we go over all columns to create the groups
		for (final ColumnData columnData : fkCandidates) {
			final Class<? extends SQLQueryable<?>> clazz = columnData.getHint(DefaultColumnHints.FOREIGN_KEY_TABLE);
			final int groupId = columnData.getIntHint(DefaultColumnHints.FOREIGN_KEY_GROUP_ID, 0);

			final OnAction onUpdate = columnData.getHint(DefaultColumnHints.FOREIGN_KEY_ON_UPDATE);
			final OnAction onDelete = columnData.getHint(DefaultColumnHints.FOREIGN_KEY_ON_DELETE);
			final DeferMode deferMode = columnData.getHint(DefaultColumnHints.FOREIGN_DEFER_MODE);
			final String fkName = columnData.getHint(DefaultColumnHints.FOREIGN_KEY_NAME);

			final String name;
			if (fkExplicitName.containsKey(clazz) && fkExplicitName.get(clazz).containsKey(groupId)) {
				final String fkExplicitAsked = this.databaseEntryUtils.resolveSQLQualifiers(instance,
						fkExplicitName.get(clazz).get(groupId));
				final SQLQueryableStructure struct = this.database.getStructure().getSimpleName(fkExplicitAsked);

				name = struct != null ? struct.getName() : fkExplicitAsked;
			} else {
				name = this.getTableName(clazz);
			}

			final ReadOnlyPair<String, Class<? extends SQLQueryable<?>>> key = Tuples.readOnly(name, clazz);
			final FkParams fkParams = foreignKeys.computeIfAbsent(key, k -> new LinkedHashMap<>())
					.computeIfAbsent(groupId, k -> new FkParams());

			if (onDelete != OnAction.NO_ACTION && fkParams.getOnDelete() != null) {
				throw new IllegalArgumentException("Opposing ON DELETE actions for foreign key: " + clazz + " with id: " + groupId + "\n"
						+ onDelete + " <> " + fkParams.getOnDelete());
			} else {
				fkParams.setOnDelete(onDelete == OnAction.NO_ACTION ? null : onDelete);
			}

			if (onUpdate != OnAction.NO_ACTION && fkParams.getOnUpdate() != null) {
				throw new IllegalArgumentException("Opposing ON UPDATE actions for foreign key: " + clazz + " with id: " + groupId + "\n"
						+ onUpdate + " <> " + fkParams.getOnUpdate());
			} else {
				fkParams.setOnUpdate(onUpdate == OnAction.NO_ACTION ? null : onUpdate);
			}

			if (deferMode != DeferMode.INITIALLY_IMMEDIATE && fkParams.getDeferMode() != null) {
				throw new IllegalArgumentException("Opposing DEFER mode for foreign key: " + clazz + " with id: " + groupId + "\n"
						+ deferMode + " <> " + fkParams.getDeferMode());
			} else {
				fkParams.setDeferMode(deferMode == DeferMode.INITIALLY_IMMEDIATE ? null : deferMode);
			}

			if (fkName != null && !fkName.trim().isEmpty() && fkParams.getName() != null && !fkParams.getName().equals(fkName)) {
				throw new IllegalArgumentException(
						"Opposing names on foreign key: " + clazz + " with id: " + groupId + "\n" + fkName + " <> " + fkParams.getName());
			} else {
				fkParams.setName(PCUtils.nullIfBlank(fkName));
			}

			fkParams.getColumns().add(columnData);
		}

		// CONSTRAINTS
		if (!primaryKeys.isEmpty()) {
			constraints.add(new PrimaryKeyData("pk_" + constraintId, primaryKeys.toArray(new ColumnData[0])));
		}

		for (final Map.Entry<Integer, MutablePair<Set<ColumnData>, String>> groupEntry : uniqueGroups.entrySet()) {
			final Pair<Set<ColumnData>, String> groupCols = groupEntry.getValue();
			constraints.add(new UniqueData(
					groupCols.hasValue() ? groupCols.getValue()
							: "uq_" + constraintId + "_"
									+ groupCols.getKey().stream().map(ColumnData::getLocalName).collect(Collectors.joining("_")),
					groupCols.getKey().toArray(new ColumnData[0]),
					groupEntry.getKey()));
		}

		for (final Pair<Set<ColumnData>, String> groupCols : indexGroups.values()) {
			constraints.add(new IndexData(
					groupCols.hasValue() ? groupCols.getValue()
							: "idx_" + constraintId + "_"
									+ groupCols.getKey().stream().map(ColumnData::getLocalName).collect(Collectors.joining("_")),
					groupCols.getKey().toArray(new ColumnData[0])));
		}

		// CHECK ON TABLE / ENTRY
		if (tableStructure.hasHint(DefaultColumnHints.CHECK)) {
			for (final Map<String, Object> forEach : tableStructure.<List<Map<String, Object>>>getHint(DefaultColumnHints.CHECK)) {
				checks.add(Tuples.readOnly(null,
						(String) forEach.get(DefaultColumnHints.CHECK_NAME),
						(String) forEach.get(DefaultColumnHints.CHECK_VALUE)));
			}
		}

		for (final Triplet<ColumnData, String, String> checkTriplet : checks) {
			final ColumnData column = checkTriplet.getFirst();
			final String name = checkTriplet.getSecond();
			String expr = checkTriplet.getThird();
			if (expr.contains(Check.FIELD_NAME)) {
				throw new InvalidPlaceholderException("Invalid '" + Check.FIELD_NAME + "' in check '" + name + "': " + expr,
						null,
						tableStructure);
			}
			expr = this.computeExpression(instance, Optional.ofNullable(column), expr);
			if (name != null && !name.trim().isEmpty()) {
				constraints.add(new CheckData(name, expr));
			} else {
				constraints.add(new CheckData("ck_" + constraintId + "_" + constraints.size(), expr));
			}
		}

		final Set<SQLQueryableDependency> dependencies = new HashSet<>();

		for (final Entry<ReadOnlyPair<String, Class<? extends SQLQueryable<?>>>, Map<Integer, FkParams>> entry : foreignKeys.entrySet()) {
			final ReadOnlyPair<String, Class<? extends SQLQueryable<?>>> key = entry.getKey();
			final Class<? extends SQLQueryable<?>> foreignQueryable = key.getValue();
			final String refTableName = key.getKey();
			final SQLQueryableStructure foreignStructure = this.getStructureFor(foreignQueryable, refTableName);
			final Map<Integer, FkParams> grouped = entry.getValue();

			for (final Entry<Integer, FkParams> x : grouped.entrySet()) {
				final FkParams group = x.getValue();

				final @Qualified String[] colNames = group.getColumns()
						.stream()
						.map(ColumnData::getLocalQualifiedName)
						.toArray(String[]::new);
				final @Qualified String[] refCols = group.getColumns()
						.stream()
						.map(a -> this.getReferencedColumnName(instance, a, foreignStructure))
						.map(this.databaseEntryUtils.getStructureVisitor()::qualifiedName)
						.toArray(String[]::new);

				if (PCUtils.duplicates(refCols)) {
					throw new IllegalArgumentException(
							"Foreign key references duplicate columns: " + String.join(", ", refCols) + " to table: " + refTableName);
				}

				final String fkName = group.getName() == null
						? "fk_" + constraintId + "_" + this.normalizeTableId(foreignStructure.getTableId()) + "_" + x.getKey()
						: group.getName();

				constraints.add(new ForeignKeyData(fkName,
						colNames,
						refCols,
						foreignQueryable,
						foreignStructure.getStructureName(),
						group.getOnDelete() == null ? OnAction.NO_ACTION : group.getOnDelete(),
						group.getOnUpdate() == null ? OnAction.NO_ACTION : group.getOnUpdate(),
						group.getDeferMode() == null ? DeferMode.INITIALLY_IMMEDIATE : group.getDeferMode()));
			}

			final ColumnData[] pks = this.databaseEntryUtils.getPrimaryKeys(foreignStructure);
			for (final Map.Entry<Integer, FkParams> group : grouped.entrySet()) {
				if (pks.length != group.getValue().getColumns().size()) {
					throw new IllegalArgumentException("Invalid number of foreign keys to table: " + refTableName + ". Expected "
							+ pks.length + " but got: " + group.getValue().getColumns().size() + " for id: " + group.getKey());
				}
			}

			dependencies.add(new SQLQueryableDependency(foreignQueryable, foreignStructure.getName()));
		}

		dependencies.removeIf(c -> c.getForeignClass().equals(instance.getTargetClass()) && c.getForeignName().equals(instance.getName()));

		tableStructure.setConstraints(constraints.toArray(new ConstraintData[0]));

		// TODO: add manual dependencies
		tableStructure.setDependencies(dependencies);
		if (tableStructure instanceof TableStructure) {
			((TableStructure) tableStructure).setState(State.RELATION_SCANNED);
		}
	}

	private String normalizeTableId(final String tableId) {
		final String[] ss = tableId.split("\\$\\$")[0].split("\\.");
		for (int i = 0; i < ss.length - 1; i++) {
			ss[i] = Character.toString(ss[i].charAt(0));
		}
		return Arrays.stream(ss).collect(Collectors.joining("_"));
	}

	public synchronized SQLQueryableStructure
			getStructureFor(final Class<? extends SQLQueryable<?>> foreignQueryable, final String refTableName) {
		return this.getInstanceFor(foreignQueryable, refTableName).getStructure();
	}

	public synchronized SQLQueryableStructure
			getStructureFor(final Class<? extends SQLQueryable<?>> foreignQueryable, final String refTableName, final boolean includeSyn) {
		return this.getInstanceFor(foreignQueryable, refTableName, includeSyn).getStructure();
	}

	public synchronized SQLQueryable<?> getInstanceFor(final Class<? extends SQLQueryable<?>> foreignQueryable, final String refTableName) {
		return this.getInstanceFor(foreignQueryable, refTableName, false);
	}

	public synchronized SQLQueryable<?>
			getInstanceFor(final Class<? extends SQLQueryable<?>> foreignQueryable, final String refTableName, final boolean includeSyn) {
		Objects.requireNonNull(foreignQueryable, "foreignQueryable is null.");

		final List<SQLQueryable<?>> candidates = this.scanned.values()
				.stream()
				.flatMap(Collection::stream)
				.filter(o -> !o.getStructure().isSynthetic() || includeSyn)
				.filter(o -> refTableName == null || refTableName.trim().isEmpty() || Objects.equals(o.getName(), refTableName)
						|| Objects.equals(o.getStructure().getDefinedName(), refTableName))
				.filter(o -> foreignQueryable.isAssignableFrom(o.getStructure().getTargetClass()))
				.collect(Collectors.toList());

		final List<SQLQueryable<?>> exactMatches = candidates.stream()
				.filter(o -> o.getStructure().getTargetClass().equals(foreignQueryable))
				.collect(Collectors.toList());

		final List<SQLQueryable<?>> matches = !exactMatches.isEmpty() ? exactMatches : candidates;

		if (matches.size() == 1) {
			return matches.get(0);
		}

		final String candidateDetails = candidates.stream()
				.map(c -> String.format(" %s %s (%s)", matches.contains(c) ? "Y" : "N", c.getName(), c.getClass().getName()))
				.collect(Collectors.joining("\n"));

		if (matches.isEmpty()) {
			throw new IllegalArgumentException("No matching SQLQueryables found for: " + foreignQueryable + " with name: " + refTableName
					+ "\nCandidates:\n" + candidateDetails);
		}

		throw new IllegalArgumentException("Too many matching SQLQueryables for: " + foreignQueryable + " with name: " + refTableName
				+ "\nCandidates:\n" + candidateDetails);
	}

	public synchronized String getReferencedColumnName(
			final SQLQueryable<?> table,
			final ColumnData columnData,
			final SQLQueryableStructure foreignStructure) {
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(columnData, "columnData is null.");
		Objects.requireNonNull(foreignStructure, "foreignStructure is null.");

		if (columnData.hasHint(DefaultColumnHints.FOREIGN_KEY_COLUMN)) {
			return this.databaseEntryUtils.resolveSQLQualifiers(table, columnData.getHint(DefaultColumnHints.FOREIGN_KEY_COLUMN));
		}

		final Class<? extends SQLQueryable<?>> refQueryable = foreignStructure.getTargetClass();
		final ColumnData[] refPks = this.databaseEntryUtils.getPrimaryKeys(foreignStructure);

		if (refPks.length > 1) {
			throw new IllegalArgumentException(
					"Foreign key references multiple primary keys in " + refQueryable.getSimpleName() + ". Specify the column explicitly.");
		} else if (refPks.length == 1) {
			return refPks[0].getLocalName();
		} else {
			throw new IllegalArgumentException(
					"Foreign key references no primary key in " + refQueryable.getSimpleName() + ". Specify the column explicitly.");
		}
	}

	private String getTableName(final Class<? extends SQLQueryable<?>> key) {
		return this.getStructureFor(key, null).getName();
	}

	public synchronized TableStructure scanSelfTableStructure(
			final AbstractDBTable<?> instance,
			final Map<String, Object> customHints,
			final Class<? extends AbstractDBTable<?>> tableClazz) {
		final Class<? extends DatabaseEntry> entryClazz = customHints.containsKey(DefaultQueryableHints.ENTRY_CLASS)
				? (Class<? extends DatabaseEntry>) customHints.get(DefaultQueryableHints.ENTRY_CLASS)
				: this.getEntryType(tableClazz);

		// We flatten the hints (Scanned Entry) > (Scanned Queryable) > (Db>Entry>Queryable>Custom)
		final Map<String, Object> actualHints = this.hintScanner.computeQueryableHints(entryClazz);
		actualHints.putAll(this.hintScanner.computeQueryableHints(tableClazz));
		actualHints.putAll(customHints);

		actualHints.computeIfAbsent(DefaultQueryableHints.TABLE_ID,
				k -> actualHints.containsKey(DefaultQueryableHints.NAME_OVERRIDE) ? actualHints.get(DefaultQueryableHints.NAME_OVERRIDE)
						: this.normalizeTableId(tableClazz.getName()));

		final SQLStructureVisitor structureVisitor = this.databaseEntryUtils.getStructureVisitor();

		final String[] queryableParts = structureVisitor.getQueryableNameParts(tableClazz, actualHints);
		final String queryableName = structureVisitor.getQueryableName(tableClazz, actualHints);
		final @Qualified String qualifiedName = structureVisitor.qualifiedName(tableClazz, actualHints);

		actualHints.put(DefaultQueryableHints.READ_ONLY, ReadOnlyDatabaseEntry.class.isAssignableFrom(entryClazz));

		final TableStructure tableStructure = new TableStructure(new StructureName(queryableName, queryableParts, qualifiedName),
				tableClazz,
				entryClazz,
				actualHints);

		instance.setTableStructure(tableStructure);
		final ColumnData[] columnDatas = this.computeColumnsFor(instance, tableStructure, entryClazz);
		tableStructure.setColumns(columnDatas);
		tableStructure.setState(State.SELF_SCANNED);

		this.registerSimpleNames(tableClazz, actualHints, tableStructure);

		return tableStructure;
	}

	public synchronized void registerSimpleNames(
			final Class<? extends SQLQueryable<?>> tableClazz,
			final Map<String, Object> queryableHints,
			final SQLQueryableStructure tableStructure) {
		if (queryableHints.containsKey(DefaultQueryableHints.DEFINED_NAME)) {
			this.database.getStructure()
					.getSimpleNames()
					.put((String) queryableHints.get(DefaultQueryableHints.DEFINED_NAME), tableStructure);
		}
		this.database.getStructure().getSimpleNames().put(tableClazz.getSimpleName(), tableStructure);
		this.database.getStructure()
				.getLinkedNames()
				.computeIfAbsent(tableClazz.getSimpleName(), k -> new HashMap<>())
				.put(tableStructure.getName(), tableStructure);
	}

	public synchronized ViewStructure scanSelfViewStructure(
			final AbstractDBView<? extends DatabaseEntry> instance,
			final Map<String, Object> customHints,
			final Class<? extends AbstractDBView<? extends DatabaseEntry>> viewClazz) {
		final Class<? extends DatabaseEntry> entryClazz = customHints.containsKey(DefaultQueryableHints.ENTRY_CLASS)
				? (Class<? extends DatabaseEntry>) customHints.get(DefaultQueryableHints.ENTRY_CLASS)
				: this.getEntryType(viewClazz);

		// We flatten the hints (Scanned Entry) > (Scanned Queryable) > (Db>Entry>Queryable>Custom)
		final Map<String, Object> actualHints = this.hintScanner.computeQueryableHints(entryClazz);
		actualHints.putAll(this.hintScanner.computeQueryableHints(viewClazz));
		actualHints.putAll(customHints);

		final SQLStructureVisitor structureVisitor = this.databaseEntryUtils.getStructureVisitor();

		final String[] queryableParts = structureVisitor.getQueryableNameParts(viewClazz, actualHints);
		final String queryableName = structureVisitor.getQueryableName(viewClazz, actualHints);
		final @Qualified String qualifiedName = structureVisitor.qualifiedName(viewClazz, actualHints);

		actualHints.put(DefaultQueryableHints.READ_ONLY, ReadOnlyDatabaseEntry.class.isAssignableFrom(entryClazz));

		final StructureName structureName = new StructureName(queryableName, queryableParts, qualifiedName);
		final ViewStructure viewStructure = new ViewStructure(structureName, viewClazz, entryClazz, actualHints);

		final ColumnData[] columns = this.computeColumnsFor(instance, viewStructure, entryClazz);
		viewStructure.setColumns(columns);

		this.registerSimpleNames(viewClazz, actualHints, viewStructure);

		return viewStructure;
	}

	public synchronized void scanViewLinks(final AbstractDBView<? extends DatabaseEntry> instance) {
		final ViewStructure viewStructure = instance.getStructure();

		final Map<String, Object> queryableHints = viewStructure.getHints();

		final List<ViewCommonTableExpressionStructure> withTables = new ArrayList<>();
		final List<ViewTableStructure> tables = new ArrayList<>();
		final List<UnionTableStructure> unionTables = new ArrayList<>();
		final List<String> groupBys = new ArrayList<>();
		final List<ViewOrderStructure> orderBys = new ArrayList<>();

		if (queryableHints.containsKey(DefaultQueryableHints.VIEW_GROUP_BY)) {
			Collections.addAll(groupBys,
					Arrays.stream((String[]) queryableHints.get(DefaultQueryableHints.VIEW_GROUP_BY))
							.map(c -> this.databaseEntryUtils.resolveSQLQualifiers(instance, c))
							.toArray(String[]::new));
		}

		if (queryableHints.containsKey(DefaultQueryableHints.VIEW_ORDER_BY)) {
			for (final Map<String, Object> orderBy : (List<Map<String, Object>>) queryableHints.get(DefaultQueryableHints.VIEW_ORDER_BY)) {
				orderBys.add(this.buildOrderBy(instance, orderBy));
			}
		}

		if (queryableHints.containsKey(DefaultQueryableHints.VIEW_ORDER_BY)) {
			for (final Map<String, Object> viewWithTable : (List<Map<String, Object>>) queryableHints
					.get(DefaultQueryableHints.VIEW_WITH_TABLES)) {
				withTables.add(this.buildWith(instance, viewWithTable));
			}
		}

		if (queryableHints.containsKey(DefaultQueryableHints.VIEW_TABLES)) {
			for (final Map<String, Object> table : (List<Map<String, Object>>) queryableHints.get(DefaultQueryableHints.VIEW_TABLES)) {
				tables.add(this.buildTable(instance, table));
			}
		}

		final String customSQL = this.databaseEntryUtils.resolveSQLQualifiers(instance,
				PCUtils.nullIfBlank((String) queryableHints.get(DefaultQueryableHints.VIEW_CUSTOM_SQL)));
		final String condition = this.databaseEntryUtils.resolveSQLQualifiers(instance,
				PCUtils.nullIfBlank((String) queryableHints.get(DefaultQueryableHints.VIEW_CONDITION)));

		viewStructure.setWithTables(withTables.toArray(new ViewCommonTableExpressionStructure[0]));
		viewStructure.setTables(tables.toArray(new ViewTableStructure[0]));
		viewStructure.setUnionTables(unionTables.toArray(new UnionTableStructure[0]));
		viewStructure.setGroupBy(groupBys.toArray(new String[0]));
		viewStructure.setOrderBy(orderBys.toArray(new ViewOrderStructure[0]));
		final boolean distinct = viewStructure.getMainTable().isDistinct();
		viewStructure.setDistinct(distinct);
		viewStructure.setCustomSQL(customSQL);
		viewStructure.setCondition(condition);

		// TODO: add manual dependencies for custom sql
		final Set<SQLQueryableDependency> dependencies = new HashSet<>();
		withTables.forEach(c -> dependencies.addAll(c.getDependencies()));
		tables.forEach(c -> dependencies.addAll(c.getDependencies()));
		unionTables.forEach(c -> dependencies.addAll(c.getDependencies()));

		// TODO: this may override scanTableLinks
		viewStructure.setDependencies(dependencies);
	}

	public synchronized ViewCommonTableExpressionStructure
			buildWith(final SQLQueryable<?> parent, final Map<String, Object> viewWithTable) {
		final ViewCommonTableExpressionStructure ws = new ViewCommonTableExpressionStructure(
				this.databaseEntryUtils.getStructureVisitor()
						.qualifiedName(PCUtils.nullIfBlank((String) viewWithTable.get(DefaultQueryableHints.VIEW_AS_NAME))),
				this.databaseEntryUtils.resolveSQLQualifiers(parent,
						PCUtils.nullIfBlank((String) viewWithTable.get(DefaultQueryableHints.VIEW_CONDITION))));

		final List<ViewColumnStructure> columns = new ArrayList<>();
		final List<ViewTableStructure> tables = new ArrayList<>();
		final List<String> groupBys = new ArrayList<>();
		final List<ViewOrderStructure> orderBys = new ArrayList<>();

		for (final Map<String, Object> tableMap : (List<Map<String, Object>>) viewWithTable.get(DefaultQueryableHints.VIEW_TABLES)) {
			tables.add(this.buildTable(parent, tableMap));
		}

		for (final Map<String, Object> columnMap : (List<Map<String, Object>>) viewWithTable.get(DefaultQueryableHints.VIEW_COLUMNS)) {
			columns.add(this.buildColumn(parent, parent, columnMap));
		}

		if (viewWithTable.containsKey(DefaultQueryableHints.VIEW_GROUP_BY)) {
			Collections.addAll(groupBys,
					Arrays.stream((String[]) viewWithTable.get(DefaultQueryableHints.VIEW_GROUP_BY))
							.map(c -> this.databaseEntryUtils.resolveSQLQualifiers(parent, c))
							.toArray(String[]::new));
		}

		for (final Map<String, Object> orderBy : (List<Map<String, Object>>) viewWithTable.get(DefaultQueryableHints.VIEW_ORDER_BY)) {
			orderBys.add(this.buildOrderBy(parent, orderBy));
		}

		ws.setColumns(columns.toArray(new ViewColumnStructure[0]));
		ws.setTables(tables.toArray(new ViewTableStructure[0]));
		ws.setGroupBy(groupBys.toArray(new String[0]));
		ws.setOrderBy(orderBys.toArray(new ViewOrderStructure[0]));

		final Set<SQLQueryableDependency> dependencies = new HashSet<>();
		Arrays.stream(ws.getTables()).forEach(table -> dependencies.add(table.getKey()));
		ws.setDependencies(dependencies);

		return ws;
	}

	public synchronized ViewOrderStructure buildOrderBy(final SQLQueryable<?> self, final Map<String, Object> orderBy) {
		final ViewOrderStructure vos = new ViewOrderStructure(
				this.databaseEntryUtils.getStructureVisitor()
						.qualifiedName(this.databaseEntryUtils.resolveSQLQualifiers(self,
								PCUtils.nullIfBlank((String) orderBy.get(DefaultQueryableHints.VIEW_ORDER_BY_EXPRESSION)))),
				(OrderBy.Type) orderBy.getOrDefault(DefaultQueryableHints.VIEW_ORDER_BY_DIR, OrderBy.Type.NONE));
		Objects.requireNonNull(vos.getExpression(), "ORDER BY expression cannot be blank/null.");
		return vos;
	}

	public synchronized ViewColumnStructure
			buildColumn(final SQLQueryable<?> parent, final SQLQueryable<?> table, final Map<String, Object> columnMap) {
		final SQLStructureVisitor structureVisitor = this.databaseEntryUtils.getStructureVisitor();

		final ViewColumnStructure cs = new ViewColumnStructure(
				structureVisitor.lastQualifiedName(this.databaseEntryUtils.resolveSQLQualifiers(table,
						PCUtils.nullIfBlank((String) columnMap.get(DefaultQueryableHints.VIEW_COLUMN_NAME)))),
				structureVisitor.lastQualifiedName(this.databaseEntryUtils.resolveSQLQualifiers(parent,
						PCUtils.nullIfBlank((String) columnMap.get(DefaultQueryableHints.VIEW_COLUMN_AS_NAME)))),
				this.databaseEntryUtils.resolveSQLQualifiers(table,
						PCUtils.nullIfBlank((String) columnMap.get(DefaultQueryableHints.VIEW_COLUMN_FUNCTION))));
		if (cs.getFunc() == null && cs.getName() == null) {
			throw new NullPointerException("Column isn't defined by name nor function.");
		}
		if (cs.getFunc() != null && cs.getAlias() == null) {
			throw new NullPointerException("Column with function requires an alias.");
		}
		return cs;
	}

	public synchronized ViewTableStructure buildTable(final SQLQueryable<?> parent, final Map<String, Object> tableMap) {
		final String sourceName = (String) tableMap.get(DefaultQueryableHints.VIEW_NAME);
		final Class<? extends SQLQueryable<?>> sourceClass = (Class<? extends SQLQueryable<?>>) tableMap
				.get(DefaultQueryableHints.VIEW_TYPE);
		final SQLQueryable<?> sourceInstance = this.getInstanceFor(sourceClass, sourceName);
		final SQLQueryableStructure sourceStructure = sourceInstance.getStructure();

		final ViewTableStructure ts = new ViewTableStructure(sourceName,
				sourceClass,
				sourceStructure.getStructureName(),
				this.databaseEntryUtils.getStructureVisitor()
						.qualifiedName(PCUtils.nullIfBlank((String) tableMap.get(DefaultQueryableHints.VIEW_AS_NAME))),
				PCUtils.nullIfBlank((String) tableMap.get(DefaultQueryableHints.VIEW_JOIN_ON_CONDITION)),
				(Table.Type) tableMap.getOrDefault(DefaultQueryableHints.VIEW_JOIN_TYPE, Table.Type.MAIN),
				(boolean) tableMap.getOrDefault(DefaultQueryableHints.VIEW_DISTINCT, false));

		if (tableMap.containsKey(DefaultQueryableHints.VIEW_COLUMNS)) {
			for (final Map<String, Object> columnMap : (List<Map<String, Object>>) tableMap.get(DefaultQueryableHints.VIEW_COLUMNS)) {
				ts.getColumns().add(this.buildColumn(parent, sourceInstance, columnMap));
			}
		}

		return ts;
	}

	public synchronized ColumnData[] computeColumnsFor(
			final SQLQueryable<?> table,
			final SQLQueryableStructure tableStructure,
			final Class<? extends DatabaseEntry> entryClazz) {
		final List<ColumnData> columns = new ArrayList<>();

		for (final Field field : this.sortFields(PCUtils.getAllFields(entryClazz))) {
			field.setAccessible(true);

			if (!field.isAnnotationPresent(Column.class)) {
				continue;
			}

			final String columnName = this.databaseEntryUtils.fieldToColumnName(field);
			final Map<String, Object> typeHints = this.hintScanner.computeTypeHints(field.getAnnotatedType());
			final ColumnType<?, ?> columnType = this.databaseEntryUtils.getColumnTypeProvider()
					.getTypeFor(field.getAnnotatedType(), new DelegatingHintOwner(typeHints));
			final Map<String, Object> columnHints = this.hintScanner.computeColumnHints(field);

			final boolean nullable = (boolean) columnHints.getOrDefault(DefaultColumnHints.NULLABLE, false);

			if (nullable && field.getType().isPrimitive()) {
				throw new InvalidColumnTypeException("Column: '" + columnName + "' defined by " + field
						+ " is a nullable of primitive type.", null, tableStructure);
			}

			final String[] fullColumnNameParts = new String[tableStructure.getNameParts().length + 1];
			System.arraycopy(tableStructure.getNameParts(), 0, fullColumnNameParts, 0, tableStructure.getNameParts().length);
			fullColumnNameParts[tableStructure.getNameParts().length] = columnName;
			final SQLStructureVisitor structureVisitor = this.databaseEntryUtils.getStructureVisitor();

			final ColumnData columnData = new ColumnData(columnName,
					structureVisitor.qualifiedName(columnName),
					new StructureName(Arrays.stream(fullColumnNameParts).collect(Collectors.joining(".")),
							fullColumnNameParts,
							structureVisitor.qualifiedName(fullColumnNameParts)),
					typeHints,
					columnType,
					new FieldStorageBinding(field),
					columnHints);

			columns.add(columnData);
		}

		return columns.toArray(new ColumnData[0]);
	}

	public synchronized String computeDefaultValue(final SQLQueryable<?> table, final ColumnData columnData) {
		if (!columnData.hasHint(DefaultColumnHints.DEFAULT_VALUE)) {
			return null;
		}

		final String input = columnData.getStringHint(DefaultColumnHints.DEFAULT_VALUE);

		if (DefaultValue.NONE.equals(input) || DefaultValue.I_KNOW.equals(input)) {
			return input;
		} else if (DefaultValue.NULL.equals(input)) {
			return null;
		}

		return this.computeExpression(table, Optional.of(columnData), input);
	}

	public synchronized String computeExpression(final SQLQueryable<?> table, final Optional<ColumnData> columnData, final String input) {
		if (input == null) {
			return null;
		}

		final Map<String, String> map = new HashMap<>();
		map.put(DatabaseEntryUtils.TABLE_NAME_KEY, table.getQualifiedName());
		columnData.ifPresent(cd -> map.put(DatabaseEntryUtils.FIELD_NAME_KEY, columnData.get().getQualifiedName()));
		return this.databaseEntryUtils.resolveSQLQualifiers(table, input, map);
	}

	public synchronized <T extends DatabaseEntry> Field getFieldFor(final Class<T> entryClazz, final String sqlName) {
		Objects.requireNonNull(entryClazz, "entryClazz is null.");
		Objects.requireNonNull(sqlName, "sqlName is null.");

		try {
			final Field field = this.findField(entryClazz, sqlName);
			if (field != null && field.isAnnotationPresent(Column.class)
					&& this.databaseEntryUtils.fieldToColumnName(field).equals(sqlName)) {
				return field;
			}
		} catch (final NoSuchFieldException e) {
			// ignore
		}

		for (final Field field : PCUtils.getAllFields(entryClazz)) {
			if (field.isAnnotationPresent(Column.class) && this.databaseEntryUtils.fieldToColumnName(field).equals(sqlName)) {
				return field;
			}
		}

		throw new IllegalArgumentException("No field for column named: '" + sqlName + "' in class: [" + entryClazz.getName() + "]");
	}

	protected synchronized Field findField(final Class<?> type, final String name) throws NoSuchFieldException {
		for (Class<?> c = type; c != null; c = c.getSuperclass()) {
			try {
				return c.getDeclaredField(name);
			} catch (final NoSuchFieldException e) {
				// keep going
			}
		}
		throw new NoSuchFieldException(name);
	}

	protected synchronized Field[] getAllFields(final Class<?> type) {
		final List<Field> fields = new ArrayList<>();
		for (Class<?> c = type; c != null; c = c.getSuperclass()) {
			fields.addAll(Arrays.asList(c.getDeclaredFields()));
		}
		return fields.toArray(new Field[fields.size()]);
	}

	public synchronized List<Field> sortFields(final Field[] fields) {
		Objects.requireNonNull(fields, "fields is null.");

		final List<Field> pkFields = new ArrayList<>();
		final List<Field> fkFields = new ArrayList<>();
		final List<Field> otherFields = new ArrayList<>();

		for (final Field field : fields) {
			if (field.isAnnotationPresent(PrimaryKey.class)) {
				pkFields.add(field);
			} else if (field.isAnnotationPresent(ForeignKey.class)) {
				fkFields.add(field);
			} else {
				otherFields.add(field);
			}
		}

		final Comparator<Field> byName = Comparator.comparing(Field::getName);

		pkFields.sort(byName);
		otherFields.sort(byName);
		fkFields.sort(byName);

		final List<Field> sorted = new ArrayList<>(pkFields);
		sorted.addAll(otherFields);
		sorted.addAll(fkFields);

		return sorted;
	}

	public synchronized <T extends DatabaseEntry> Class<T> getEntryType(final Class<? extends SQLQueryable<?>> tableClass) {
		Objects.requireNonNull(tableClass, "tableClass is null.");

		final Class<?> result = this.findEntryType(tableClass);

		if (result != null) {
			return (Class<T>) result;
		}

		throw new IllegalArgumentException("Could not determine DatabaseEntry type from " + tableClass.getName());
	}

	private Class<?> findEntryType(final Class<?> type) {
		if (type == null || type == Object.class) {
			return null;
		}

		for (final Type genericInterface : type.getGenericInterfaces()) {
			final Class<?> result = this.findEntryType(genericInterface);

			if (result != null) {
				return result;
			}
		}

		final Class<?> resultFromSuperclass = this.findEntryType(type.getGenericSuperclass());

		if (resultFromSuperclass != null) {
			return resultFromSuperclass;
		}

		for (final Class<?> iface : type.getInterfaces()) {
			final Class<?> result = this.findEntryType(iface);

			if (result != null) {
				return result;
			}
		}

		return this.findEntryType(type.getSuperclass());
	}

	private Class<?> findEntryType(final Type type) {
		if (type == null) {
			return null;
		}

		if (type instanceof ParameterizedType) {
			final ParameterizedType pt = (ParameterizedType) type;
			final Class<?> rawType = PCUtils.getRawClass(pt.getRawType());

			if (rawType != null && SQLQueryable.class.isAssignableFrom(rawType)) {
				for (final Type typeArg : pt.getActualTypeArguments()) {
					final Class<?> rawArg = PCUtils.getRawClass(typeArg);

					if (rawArg != null && DatabaseEntry.class.isAssignableFrom(rawArg)) {
						return rawArg;
					}
				}
			}

			return this.findEntryType(rawType);
		}

		if (type instanceof Class<?>) {
			return this.findEntryType((Class) type);
		}

		return null;
	}

	@Override
	public synchronized String toString() {
		return "DatabaseScanner [database=" + PCUtils.toSimpleIdentityString(this.database) + ", databaseEntryUtils="
				+ PCUtils.toSimpleIdentityString(this.databaseEntryUtils) + ", forScan=" + this.forScan + ", scanned="
				+ this.scanned.entrySet()
						.stream()
						.map(c -> c.getKey().getName() + "=" + c.getValue())
						.collect(Collectors.joining(", ", "[", "]"))
				+ ", baseHints=" + this.baseHints + ", hintScanner=" + this.hintScanner + ", dependencyTree=" + this.dependencyTree + "]";
	}

	@Override
	public synchronized Map<String, Object> toMap() {
		final Map<String, Object> map = new HashMap<>();

		map.put("database", PCUtils.toSimpleIdentityString(this.database));
		map.put("databaseEntryUtils", PCUtils.toSimpleIdentityString(this.databaseEntryUtils));
		map.put("forScan", this.forScan);
		map.put("scanned", this.scanned);
		map.put("baseHints", this.baseHints);
		map.put("hintScanner", this.hintScanner);
		map.put("dependencyTree", this.dependencyTree);

		return map;
	}

}
