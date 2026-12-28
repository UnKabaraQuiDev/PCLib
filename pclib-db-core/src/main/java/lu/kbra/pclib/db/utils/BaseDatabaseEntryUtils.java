package lu.kbra.pclib.db.utils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import lu.kbra.pclib.PCUtils;
import lu.kbra.pclib.datastructure.tuple.Pair;
import lu.kbra.pclib.datastructure.tuple.ReadOnlyPair;
import lu.kbra.pclib.datastructure.tuple.Tuples;
import lu.kbra.pclib.db.annotations.entry.Factory;
import lu.kbra.pclib.db.annotations.entry.ForeignKey;
import lu.kbra.pclib.db.annotations.entry.Insert;
import lu.kbra.pclib.db.annotations.entry.Load;
import lu.kbra.pclib.db.annotations.entry.PrimaryKey;
import lu.kbra.pclib.db.annotations.entry.Update;
import lu.kbra.pclib.db.dbms.registry.ColumnTypeRegistry;
import lu.kbra.pclib.db.dbms.registry.EncodingTypeRegistry;
import lu.kbra.pclib.db.domain.column.ColumnData;
import lu.kbra.pclib.db.domain.column.meta.DefaultColumnHints;
import lu.kbra.pclib.db.domain.column.type.ColumnType;
import lu.kbra.pclib.db.domain.dialect.SQLFunctionResolver;
import lu.kbra.pclib.db.domain.dialect.SQLFunctionResolvers;
import lu.kbra.pclib.db.domain.dialect.SQLStructureVisitor;
import lu.kbra.pclib.db.domain.dialect.SQLStructureVisitors;
import lu.kbra.pclib.db.domain.table.ConstraintData;
import lu.kbra.pclib.db.domain.table.DatabaseStructure;
import lu.kbra.pclib.db.domain.table.SQLQueryableStructure;
import lu.kbra.pclib.db.domain.table.TreeStringConvertible;
import lu.kbra.pclib.db.domain.table.UniqueData;
import lu.kbra.pclib.db.exception.DBException;
import lu.kbra.pclib.db.exception.DataReadException;
import lu.kbra.pclib.db.exception.DataStoreException;
import lu.kbra.pclib.db.exception.DecodeFailedException;
import lu.kbra.pclib.db.exception.FieldStoreFailedException;
import lu.kbra.pclib.db.exception.InvalidPlaceholderException;
import lu.kbra.pclib.db.exception.InvalidReturnTypeException;
import lu.kbra.pclib.db.exception.MethodInvocationFailedException;
import lu.kbra.pclib.db.exception.NoMatchingColumnException;
import lu.kbra.pclib.db.exception.NoMatchingStructureException;
import lu.kbra.pclib.db.exception.NoNonNullKeyException;
import lu.kbra.pclib.db.exception.NoPrimaryKeyException;
import lu.kbra.pclib.db.exception.NoUniqueKeyException;
import lu.kbra.pclib.db.exception.NoUpdateColumnException;
import lu.kbra.pclib.db.exception.PropertyNotFoundException;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.table.AbstractDBTable;
import lu.kbra.pclib.db.utils.impl.ColumnTypeProvider;
import lu.kbra.pclib.db.utils.impl.DatabaseEntryUtils;
import lu.kbra.pclib.db.utils.impl.EntryInstanceProvider;
import lu.kbra.pclib.db.utils.impl.EntryInstanceProvider.ArgData;
import lu.kbra.pclib.db.utils.impl.EntryInstanceProvider.FactoryMethod;
import lu.kbra.pclib.db.utils.impl.StorageBinding;
import lu.kbra.pclib.db.utils.registry.DefaultColumnTypeProvider;
import lu.kbra.pclib.db.utils.registry.DefaultEncodingTypeProvider;
import lu.kbra.pclib.impl.function.ThrowingFunction;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@AllArgsConstructor
public class BaseDatabaseEntryUtils implements DatabaseEntryUtils, TreeStringConvertible {

	protected final String dbmsQualifierName;

	protected HintScanner hintScanner;
	protected ColumnTypeProvider columnTypeProvider;
	protected EntryInstanceProvider entryInstanceProvider;
	protected SQLFunctionResolver functionResolver;
	protected SQLStructureVisitor structureVisitor;
	protected SQLQueryableHookManager queryableHookManager;
	protected DatabaseScanner databaseScanner;

	protected Map<String, Object> options = new HashMap<>();

	public BaseDatabaseEntryUtils(final String protocolName) {
		Objects.requireNonNull(protocolName, "protocolName is null.");
		this.dbmsQualifierName = protocolName;
		this.structureVisitor = SQLStructureVisitors.forProtocol(protocolName);
		this.functionResolver = SQLFunctionResolvers.forProtocol(protocolName);
		this.hintScanner = new HintScanner(protocolName);
		this.columnTypeProvider = new DefaultColumnTypeProvider(new DefaultEncodingTypeProvider());
		this.entryInstanceProvider = new DefaultEntryInstanceProvider();
		this.queryableHookManager = new SQLQueryableHookManager();
		this.loadClasspathTypes();
	}

	public BaseDatabaseEntryUtils(
			final ColumnTypeRegistry columnTypeRegistry,
			final EncodingTypeRegistry encodingTypeRegistry,
			final String protocolName) {
		Objects.requireNonNull(protocolName, "protocolName is null.");
		this.dbmsQualifierName = protocolName;
		this.structureVisitor = SQLStructureVisitors.forProtocol(protocolName);
		this.functionResolver = SQLFunctionResolvers.forProtocol(protocolName);
		this.hintScanner = new HintScanner(protocolName);
		this.columnTypeProvider = new DefaultColumnTypeProvider(new DefaultEncodingTypeProvider());
		this.entryInstanceProvider = new DefaultEntryInstanceProvider();
		this.queryableHookManager = new SQLQueryableHookManager();
		this.loadTypes(encodingTypeRegistry);
		this.loadTypes(columnTypeRegistry);
	}

	public BaseDatabaseEntryUtils(
			final String protocolName,
			final SQLStructureVisitor structureVisitor,
			final SQLFunctionResolver functionResolver) {
		Objects.requireNonNull(protocolName, "protocolName is null.");
		Objects.requireNonNull(structureVisitor, "structureVisitor is null.");
		Objects.requireNonNull(functionResolver, "functionResolver is null.");
		this.dbmsQualifierName = protocolName;
		this.structureVisitor = structureVisitor;
		this.functionResolver = functionResolver;
		this.hintScanner = new HintScanner(protocolName);
		this.columnTypeProvider = new DefaultColumnTypeProvider(new DefaultEncodingTypeProvider());
		this.entryInstanceProvider = new DefaultEntryInstanceProvider();
		this.queryableHookManager = new SQLQueryableHookManager();
		this.loadClasspathTypes();
	}

	public BaseDatabaseEntryUtils(
			final ColumnTypeRegistry columnTypeRegistry,
			final EncodingTypeRegistry encodingTypeRegistry,
			final String protocolName,
			final SQLStructureVisitor structureVisitor,
			final SQLFunctionResolver functionResolver) {
		Objects.requireNonNull(protocolName, "protocolName is null.");
		Objects.requireNonNull(structureVisitor, "structureVisitor is null.");
		Objects.requireNonNull(functionResolver, "functionResolver is null.");
		this.dbmsQualifierName = protocolName;
		this.structureVisitor = structureVisitor;
		this.functionResolver = functionResolver;
		this.hintScanner = new HintScanner(protocolName);
		this.columnTypeProvider = new DefaultColumnTypeProvider(new DefaultEncodingTypeProvider());
		this.entryInstanceProvider = new DefaultEntryInstanceProvider();
		this.queryableHookManager = new SQLQueryableHookManager();
		this.loadTypes(encodingTypeRegistry);
		this.loadTypes(columnTypeRegistry);
	}

	@Override
	public void appendColumnTypes(final ColumnTypeRegistry columnTypeRegistry) {
		columnTypeRegistry.registerColumnTypes(this.columnTypeProvider.getColumnTypeFactories());
	}

	@Override
	public void appendEncodingTypes(final EncodingTypeRegistry encodingTypeRegistry) {
		encodingTypeRegistry.registerEncodingTypes(this.getEncodingTypeProvider().getEncodingTypeFactories());
	}

	@Override
	public <T extends DatabaseEntry> void fillInsert(final AbstractDBTable<? extends T> table, final T data, final ResultSet rs)
			throws SQLException {
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(data, "data is null.");
		Objects.requireNonNull(rs, "rs is null.");

		try {
			int index = 1;
			for (final ColumnData columnData : this.getPrimaryKeys(table)) {
				if (!columnData.isPrimaryKey() || !columnData.isAutoIncrement()) {
					continue;
				}

				final StorageBinding storageBinding = columnData.getStorageBinding();
				if (columnData.hasDefaultValue() && !PCUtils.getRawClass(storageBinding.getGenericType()).isPrimitive()
						&& storageBinding.get(data) != null) {
					continue;
				}

				final String columnName = columnData.getLocalName();
				final ColumnType<Object, ?> type = columnData.getType();

				final Object value;
				try {
					value = type.load(rs, index, storageBinding.getGenericType());
				} catch (final Exception e) {
					throw new DecodeFailedException(
							"Failed to decode value/update field for: " + columnName + " [" + index + "] with value '"
									+ PCUtils.try_(() -> rs.getObject(columnName), t -> "[Column not found]") + "'",
							e);
				}

				storageBinding.set(data, rs.wasNull() ? null : value);

				index++;
			}

			final Method insertMethod = this.getInsertMethod(table.getEntryClass());
			if (insertMethod != null) {
				try {
					insertMethod.invoke(data);
				} catch (final Exception e) {
					throw new MethodInvocationFailedException("Exception while invoking insert method.", e);
				}
			}
		} catch (final Exception e) {
			throw new DataStoreException("Failed to update fields on " + table.getStructure() + " for input: " + PCUtils.asMap(rs), e);
		}
	}

	@Override
	public <T extends DatabaseEntry> void fillLoad(final SQLQueryable<? extends T> table, final T data, final ResultSet rs)
			throws SQLException {
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(data, "data is null.");
		Objects.requireNonNull(rs, "rs is null.");

		try {
			for (final ColumnData columnData : table.getStructure().getColumns()) {
				final StorageBinding storageBinding = columnData.getStorageBinding();

				final String columnName = columnData.getLocalName();
				final ColumnType<Object, ?> type = columnData.getType();

				final Object value;
				try {
					value = type.load(rs, columnName, storageBinding.getGenericType());
				} catch (final Exception e) {
					throw new DecodeFailedException(
							"Failed to decode value/update field for: " + columnName + " with value '" + rs.getObject(columnName) + "'",
							e);
				}

				storageBinding.set(data, rs.wasNull() ? null : value);
			}

			final Method loadMethod = this.getLoadMethod(table.getEntryClass());
			if (loadMethod != null) {
				try {
					loadMethod.invoke(data);
				} catch (final Exception e) {
					throw new MethodInvocationFailedException("Exception while invoking load method.", e);
				}
			}
		} catch (final Exception e) {
			throw new DataStoreException("Failed to update fields for input: " + PCUtils.asMap(rs), null, table.getStructure(), e);
		}
	}

	@Override
	public <T extends DatabaseEntry> void fillUpdate(final SQLQueryable<? extends T> table, final T data) throws SQLException {
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(data, "data is null.");

		final Method loadMethod = this.getUpdateMethod(table.getEntryClass());
		if (loadMethod != null) {
			try {
				loadMethod.invoke(data);
			} catch (final Exception e) {
				throw new MethodInvocationFailedException("Exception while invoking update method.", e);
			}
		}
	}

	@Override
	public <T extends DatabaseEntry> void fillLoadAll(
			final SQLQueryable<? extends T> table,
			final Class<T> entryClazz,
			final ResultSet rs,
			final Consumer<T> listExporter)
			throws SQLException {
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(entryClazz, "entryClazz is null.");
		Objects.requireNonNull(rs, "rs is null.");
		Objects.requireNonNull(listExporter, "listExporter is null.");

		final ResultSetMetaData resultMetaData = rs.getMetaData();
		final int columnCount = resultMetaData.getColumnCount();
		final String[] columns = new String[columnCount];
		for (int i = 0; i < columns.length; i++) {
			columns[i] = resultMetaData.getColumnLabel(i + 1);
		}

		final FactoryMethod factoryMethod = this.entryInstanceProvider.getFactoryMethod(table, columns);

		if (factoryMethod != null) {

			while (rs.next()) {
				final T copy = this.fillLoad(entryClazz, rs, factoryMethod);
				listExporter.accept(copy);
			}

		} else {

			while (rs.next()) {
				final T copy = this.entryInstanceProvider.instance(table);
				this.fillLoad(table, copy, rs);
				listExporter.accept(copy);
			}

		}
	}

	@Override
	public <T extends DatabaseEntry> T fillLoad(final Class<T> entryClazz, final ResultSet rs, final FactoryMethod factoryMethod)
			throws SQLException {
		final List<ArgData> mapping = factoryMethod.getArgs();
		final ThrowingFunction<Object[], ? extends DatabaseEntry, DBException> factory = factoryMethod.getFunction();
		final Method loadMethod = this.getLoadMethod(entryClazz);

		try {
			final Object[] params = new Object[mapping.size()];
			for (final ArgData pair : mapping) {
				final String columnName = pair.getName();
				final ColumnData columnData = pair.getColumnData();
				final ColumnType<Object, ?> type = columnData.getType();

				try {
					final Object value = type.load(rs, columnName, pair.getType());
					params[pair.getIndex()] = rs.wasNull() ? null : value;
				} catch (final Exception e) {
					throw new DataReadException(
							"Failed to decode value/update field for: " + columnData.getLocalName() + " as " + columnName + " with value '"
									+ rs.getObject(columnName) + "'",
							e);
				}
			}

			final T data = (T) factory.apply(params);

			if (loadMethod != null) {
				try {
					loadMethod.invoke(data);
				} catch (final Exception e) {
					throw new MethodInvocationFailedException("Exception while invoking load method.", e);
				}
			}

			return data;
		} catch (final Exception e) {
			throw new FieldStoreFailedException("Failed to update fields on " + entryClazz + " for input: " + PCUtils.asMap(rs), e);
		}
	}

	// TODO: move this to SQLStructure something
	@Override
	public ColumnData getColumnFor(final SQLQueryableStructure structure, final String localName) {
		Objects.requireNonNull(structure, "structure is null.");
		Objects.requireNonNull(localName, "localName is null.");

		for (final ColumnData cd : structure.getColumns()) {
			if (cd.getLocalName().equals(localName)) {
				return cd;
			}
		}

		throw new NoMatchingColumnException("No column with name: " + localName + " found on: " + structure);
	}

	@Override
	public ColumnData getColumnForMember(final SQLQueryableStructure structure, final String fieldName) {
		Objects.requireNonNull(structure, "structure is null.");
		Objects.requireNonNull(fieldName, "fieldName is null.");

		for (final ColumnData cd : structure.getColumns()) {
			if (fieldName.equals(cd.getStorageBinding().getMemberName())) {
				return cd;
			}
		}

		throw new NoMatchingColumnException("No field with name: " + fieldName + " found on: " + structure);
	}

	@Override
	@Deprecated
	public <T extends DatabaseEntry> ColumnData[] getInsertGeneratedColumns(final AbstractDBTable<? extends T> table) {
		Objects.requireNonNull(table, "table is null");

		final List<ColumnData> generatedKeys = new ArrayList<>();

		for (final ColumnData columnData : table.getStructure().getColumns()) {
			if (columnData.isAutoIncrement() || columnData.hasDefaultValue() || columnData.isGenerated()) {
				generatedKeys.add(columnData);
			}
		}

		return generatedKeys.toArray(new ColumnData[0]);
	}

	@Override
	@Deprecated
	public <T extends DatabaseEntry> String[] getInsertGeneratedColumnNames(final AbstractDBTable<? extends T> table) {
		Objects.requireNonNull(table, "table is null.");

		return Arrays.stream(this.getInsertGeneratedColumns(table)).map(ColumnData::getLocalName).toArray(String[]::new);
	}

	@Override
	public <T extends DatabaseEntry> Method getInsertMethod(final Class<T> dataClazz) {
		Objects.requireNonNull(dataClazz, "dataClazz is null.");

		for (final Method m : dataClazz.getDeclaredMethods()) {
			if (m.isAnnotationPresent(Insert.class)) {
				m.setAccessible(true);
				return m;
			}
		}

		return null;
	}

	@Override
	public <T extends DatabaseEntry> Method getLoadMethod(final Class<T> dataClazz) {
		Objects.requireNonNull(dataClazz, "dataClazz is null.");

		for (final Method m : dataClazz.getDeclaredMethods()) {
			if (m.isAnnotationPresent(Load.class)) {
				m.setAccessible(true);
				return m;
			}
		}

		return null;
	}

	@Override
	public <T extends DatabaseEntry> String[] getNonNullKeys(final SQLQueryable<? extends T> instance, final T data) {
		Objects.requireNonNull(instance, "instance is null.");
		Objects.requireNonNull(data, "data is null.");

		return this.getNonNullValues(instance, data).keySet().toArray(new String[0]);
	}

	@Override
	public <T extends DatabaseEntry> Map<String, Object> getNonNullValues(final SQLQueryable<? extends T> instance, final T data) {
		Objects.requireNonNull(instance, "instance is null.");
		Objects.requireNonNull(data, "data is null.");

		final Map<String, Object> result = new HashMap<>();

		for (final ColumnData columnData : this.getNonNullColumns(instance)) {
			if (columnData.isGenerated() || columnData.isPrimaryKey() || columnData.hasOnUpdate() || columnData.hasUpdateExpression()) {
				continue;
			}

			try {
				final StorageBinding storageBinding = columnData.getStorageBinding();
				final Object value = storageBinding.get(data);

				if (value == null) {
					continue;
				}

				result.put(columnData.getLocalName(), value);
			} catch (final Exception e) {
				throw new DataReadException(instance.getStructure(), e);
			}
		}

		return result;
	}

	@Override
	public <T extends DatabaseEntry> String getPreparedDeleteSQL(final AbstractDBTable<? extends T> table) {
		Objects.requireNonNull(table, "table is null.");

		final String[] pkNames = this.getPrimaryKeyNames(table);
		if (pkNames.length == 0) {
			throw new NoPrimaryKeyException("No primary key defined on.", null, table.getStructure());
		}

		return this.structureVisitor.safeDelete(table, pkNames);
	}

	@Override
	public <T extends DatabaseEntry> String getPreparedInsertSQL(final AbstractDBTable<? extends T> table, final T data) {
		Objects.requireNonNull(data, "data is null.");
		Objects.requireNonNull(table, "table is null.");

		final ColumnData[] insertColumns = Arrays.stream(this.getInsertColumns(table))
				.filter(column -> !this.usesInsertDefault(column, data))
				.toArray(ColumnData[]::new);
		final String[] columns = Arrays.stream(insertColumns).map(ColumnData::getLocalName).toArray(String[]::new);
		if (Arrays.stream(insertColumns).noneMatch(ColumnData::hasInsertExpression)) {
			return this.structureVisitor.safeInsert(table, columns);
		}

		final String[] expressions = Arrays.stream(insertColumns)
				.map(column -> column.getHint(DefaultColumnHints.INSERT_EXPR, "?"))
				.toArray(String[]::new);
		return this.structureVisitor.safeInsertExpr(table, columns, expressions);
	}

	@Override
	public <T extends DatabaseEntry> BitSet computeInsertColumnMask(final AbstractDBTable<? extends T> table, final T data) {
		final ColumnData[] insertColumns = this.getInsertColumns(table);
		final BitSet columnMask = new BitSet();

		for (int i = 0; i < insertColumns.length; i++) {
			final ColumnData column = insertColumns[i];
			if (!this.usesInsertDefault(column, data)) {
				columnMask.set(i);
			}
		}

		return columnMask;
	}

	private boolean usesInsertDefault(final ColumnData column, final DatabaseEntry data) {
		return this.canUseInsertDefault(column) && column.getStorageBinding().get(data) == null;
	}

	private boolean canUseInsertDefault(final ColumnData column) {
		return column.hasDefaultValue() && !column.hasInsertExpression();
	}

	@Override
	public <T extends DatabaseEntry> String
			getPreparedSelectCountNotNullSQL(final SQLQueryable<? extends T> instance, final String[] notNullKeys) {
		Objects.requireNonNull(instance, "instance is null.");
		Objects.requireNonNull(notNullKeys, "notNullKeys is null.");

		if (notNullKeys.length == 0) {
			throw new NoNonNullKeyException("No non-null keys found.", null, instance.getStructure());
		}

		final boolean[] isNull = new boolean[notNullKeys.length];
		Arrays.fill(isNull, false);
		return this.structureVisitor.safeSelectCountUniqueCollision(instance, new String[][] { notNullKeys }, new boolean[][] { isNull });
	}

	@Override
	public <T extends DatabaseEntry> String
			getPreparedSelectCountUniqueSQL(final SQLQueryable<? extends T> table, final String[][] uniqueKeys, final boolean[][] isNull) {
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(uniqueKeys, "uniqueKeys is null.");
		Objects.requireNonNull(isNull, "isNull is null.");

		if (uniqueKeys.length == 0) {
			throw new NoUniqueKeyException("No unique keys found.", null, table.getStructure());
		}

		return this.structureVisitor.safeSelectCountUniqueCollision(table, uniqueKeys, isNull);
	}

	@Override
	public <T extends DatabaseEntry> String getPreparedSelectSQL(final SQLQueryable<? extends T> table) {
		Objects.requireNonNull(table, "table is null.");

		final ColumnData[] whereColumns = this.getPrimaryKeys(table);

		if (whereColumns.length == 0) {
			throw new NoPrimaryKeyException("No primary key defined.", null, table.getStructure());
		}

		return this.structureVisitor.safeSelect(table, Arrays.stream(whereColumns).map(ColumnData::getLocalName).toArray(String[]::new));
	}

	@Override
	public <T extends DatabaseEntry> String getPreparedSelectAllSQL(final SQLQueryable<? extends T> table, final int count) {
		Objects.requireNonNull(table, "table is null.");

		final ColumnData[] whereColumns = this.getPrimaryKeys(table);

		if (whereColumns.length == 0) {
			throw new NoPrimaryKeyException("No primary key defined.", null, table.getStructure());
		}

		return this.structureVisitor
				.safeSelect(table, Arrays.stream(whereColumns).map(ColumnData::getLocalName).toArray(String[]::new), count);
	}

	@Override
	public <T extends DatabaseEntry> String getPreparedDeleteAllSQL(final AbstractDBTable<? extends T> table, final int count) {
		Objects.requireNonNull(table, "table is null.");

		final String[] pkNames = this.getPrimaryKeyNames(table);
		if (pkNames.length == 0) {
			throw new NoPrimaryKeyException("No primary key defined on.", null, table.getStructure());
		}

		return this.structureVisitor.safeDelete(table, pkNames, count);
	}

	@Override
	public <T extends DatabaseEntry> String
			getPreparedSelectUniqueSQL(final SQLQueryable<? extends T> table, final String[][] uniqueKeys, final boolean[][] nullable) {
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(uniqueKeys, "uniqueKeys is null.");
		Objects.requireNonNull(nullable, "nullable is null.");

		if (uniqueKeys.length == 0) {
			throw new NoUniqueKeyException("No unique keys found.", null, table.getStructure());
		}

		return this.structureVisitor.safeSelectUniqueCollision(table, uniqueKeys, nullable);
	}

	@Override
	public <T extends DatabaseEntry> String getPreparedUpdateSQL(final AbstractDBTable<? extends T> table) {
		Objects.requireNonNull(table, "table is null.");

		final String[] setColumns = this.getUpdateColumnsExpr(table);
		if (setColumns.length == 0) {
			throw new NoUpdateColumnException("No columns to update.", null, table.getStructure());
		}

		final String[] whereColumns = this.getPrimaryKeyNames(table);
		if (whereColumns.length == 0) {
			throw new NoPrimaryKeyException("No primary key defined.", null, table.getStructure());
		}

		return this.structureVisitor.safeUpdateExpr(table, setColumns, whereColumns);
	}

	@Override
	public <T extends DatabaseEntry> ReadOnlyPair<String[][], boolean[][]>
			getUniqueKeys(final SQLQueryable<? extends T> table, final T data) {
		return this.getUniqueKeys(table, data, SQLQueryable.EMPTY_INT_ARRAY);
	}

	@Override
	public <T extends DatabaseEntry> ReadOnlyPair<String[][], boolean[][]>
			getUniqueKeys(final SQLQueryable<? extends T> table, final T data, final int... groupIds) {
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(data, "data is null.");

		if (table.getStructure().getConstraints().length == 0) {
			return Tuples.readOnly(new String[0][0], new boolean[0][0]);
		}

		final Map<String, Pair<Object, Boolean>>[] uniqueValues = this.getUniqueValues(table, data, groupIds);

		final String[][] uniqueKeys = new String[uniqueValues.length][];
		final boolean[][] nullable = new boolean[uniqueValues.length][];

		for (int i = 0; i < uniqueValues.length; i++) {
			final Map<String, Pair<Object, Boolean>> map = uniqueValues[i];

			uniqueKeys[i] = new String[map.size()];
			nullable[i] = new boolean[map.size()];

			int j = 0;
			for (final Map.Entry<String, Pair<Object, Boolean>> entry : map.entrySet()) {
				uniqueKeys[i][j] = entry.getKey();
				nullable[i][j] = entry.getValue().getValue();
				j++;
			}
		}

		return Tuples.readOnly(uniqueKeys, nullable);
	}

	@Override
	public <T extends DatabaseEntry> Map<String, Pair<Object, Boolean>>[]
			getUniqueValues(final SQLQueryable<? extends T> table, final T data) {
		return this.getUniqueValues(table, data, SQLQueryable.EMPTY_INT_ARRAY);
	}

	@Override
	public <T extends DatabaseEntry> Map<String, Pair<Object, Boolean>>[]
			getUniqueValues(final SQLQueryable<? extends T> table, final T data, final int... groupIds) {
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(data, "data is null.");

		final ConstraintData[] allConstraints = table.getStructure().getConstraints();
		Objects.requireNonNull(allConstraints, "allConstraints is null.");
		if (allConstraints.length == 0) {
			return new Map[0];
		}

		final List<UniqueData> uniqueConstraints = Arrays.stream(allConstraints)
				.filter(UniqueData.class::isInstance)
				.map(UniqueData.class::cast)
				.filter(unique -> groupIds.length == 0 || Arrays.stream(groupIds).anyMatch(id -> id == unique.getGroupId()))
				.collect(Collectors.toList());

		final Map<String, Pair<Object, Boolean>>[] result = new Map[uniqueConstraints.size()];

		for (int i = 0; i < uniqueConstraints.size(); i++) {
			final UniqueData unique = uniqueConstraints.get(i);
			final ColumnData[] columns = unique.getColumns();

			final Map<String, Pair<Object, Boolean>> keyMap = new LinkedHashMap<>();

			for (final ColumnData columnData : columns) {
				final StorageBinding storageBinding = columnData.getStorageBinding();

				final Object value = storageBinding.get(data);
				keyMap.put(columnData.getLocalName(), Tuples.readOnly(value, columnData.isNullable()));
			}

			result[i] = keyMap;
		}

		final List<Map<String, Pair<Object, Boolean>>> cleanedUniques = Arrays.stream(result)
				.filter(map -> map.values().stream().map(Pair::getKey).anyMatch(Objects::nonNull))
				.collect(Collectors.toList());

		return cleanedUniques.toArray(new HashMap[0]);
	}

	public <T extends DatabaseEntry> Method getUpdateMethod(final Class<T> dataClazz) {
		Objects.requireNonNull(dataClazz, "dataClazz is null.");

		for (final Method m : dataClazz.getDeclaredMethods()) {
			if (m.isAnnotationPresent(Update.class)) {
				m.setAccessible(true);
				return m;
			}
		}

		return null;
	}

	public DatabaseEntryUtils loadClasspathTypes() {
		this.getEncodingTypeProvider().getEncodingTypeFactories().clear();
		ServiceLoader.load(EncodingTypeRegistry.class).forEach(t -> {
			if (!t.supports(this.dbmsQualifierName) || !t.shouldRegister()) {
				return;
			}

			this.appendEncodingTypes(t);
		});
		this.columnTypeProvider.getColumnTypeFactories().clear();
		ServiceLoader.load(ColumnTypeRegistry.class).forEach(t -> {
			if (!t.supports(this.dbmsQualifierName) || !t.shouldRegister()) {
				return;
			}

			this.appendColumnTypes(t);
		});
		return this;
	}

	public DatabaseEntryUtils loadTypes(final ColumnTypeRegistry registry) {
		if (registry == null) {
			return this;
		}
		this.columnTypeProvider.getColumnTypeFactories().clear();
		this.appendColumnTypes(registry);
		return this;
	}

	public DatabaseEntryUtils loadTypes(final EncodingTypeRegistry registry) {
		if (registry == null) {
			return this;
		}
		this.getEncodingTypeProvider().getEncodingTypeFactories().clear();
		this.appendEncodingTypes(registry);
		return this;
	}

	@Override
	public <T extends DatabaseEntry> void
			prepareDeleteSQL(final PreparedStatement stmt, final AbstractDBTable<? extends T> table, final T data) throws SQLException {
		Objects.requireNonNull(stmt, "stmt is null.");
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(data, "data is null.");

		int index = 1;
		for (final ColumnData columnData : this.getPrimaryKeys(table)) {
			final StorageBinding storageBinding = columnData.getStorageBinding();
			final Object value = storageBinding.get(data);

			final ColumnType<Object, ?> type = columnData.getType();
			type.store(stmt, index, value);
			index += type.storeLength(index, value);
		}
	}

	@Override
	public <T extends DatabaseEntry> void
			prepareInsertSQL(final PreparedStatement stmt, final AbstractDBTable<? extends T> table, final T data) throws SQLException {
		Objects.requireNonNull(stmt, "stmt is null.");
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(data, "data is null.");

		int index = 1;
		for (final ColumnData columnData : this.getInsertColumns(table)) {
			if (columnData.hasInsertExpression() && !columnData.needsInsertExpressionValue()) {
				continue;
			}

			final StorageBinding storageBinding = columnData.getStorageBinding();
			final Object value = storageBinding.get(data);
			if (value == null && this.canUseInsertDefault(columnData)) {
				continue;
			}

			try {
				final ColumnType<Object, ?> type = columnData.getType();
				type.store(stmt, index, value);
				index += type.storeLength(index, value);
			} catch (final Exception e) {
				throw new DataStoreException("Failed to store field value (" + storageBinding + ")", null, table.getStructure(), e);
			}
		}
	}

	@Override
	public <T extends DatabaseEntry> void prepareSelectCountNotNullSQL(
			final PreparedStatement stmt,
			final SQLQueryable<? extends T> table,
			final String[] notNullKeys,
			final T data)
			throws SQLException {
		Objects.requireNonNull(stmt, "stmt is null.");
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(notNullKeys, "notNullKeys is null.");
		Objects.requireNonNull(data, "data is null.");

		if (notNullKeys.length == 0) {
			throw new NoUniqueKeyException("No unique keys found.", null, table.getStructure());
		}

		try {
			int index = 1;
			for (final String columnName : notNullKeys) {
				final ColumnData column = this.getColumnFor(table, columnName);

				final StorageBinding storageBinding = column.getStorageBinding();
				final Object value = storageBinding.get(data);

				final ColumnType<Object, ?> type = column.getType();
				type.store(stmt, index, value);
				index += type.storeLength(index, value);
			}
		} catch (final Exception e) {
			throw new DataStoreException(table.getStructure(), e);
		}
	}

	@Override
	public <T extends DatabaseEntry> void prepareSelectCountUniqueSQL(
			final PreparedStatement stmt,
			final SQLQueryable<? extends T> table,
			final String[][] uniqueKeys,
			final boolean[][] nullable,
			final T data)
			throws SQLException {
		Objects.requireNonNull(stmt, "stmt is null.");
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(uniqueKeys, "uniqueKeys is null.");
		Objects.requireNonNull(nullable, "nullable is null.");

		if (uniqueKeys.length == 0) {
			throw new NoUniqueKeyException("No unique keys found.", null, table.getStructure());
		}

		try {
			int index = 1;

			for (int i = 0; i < uniqueKeys.length; i++) {
				final String[] keys = uniqueKeys[i];

				for (int j = 0; j < keys.length; j++) {
					final String column = keys[j];

					final ColumnData columnData = this.getColumnFor(table, column);
					final StorageBinding storage = columnData.getStorageBinding();
					final Object value = storage.get(data);
					final ColumnType<Object, ?> type = columnData.getType();

					type.store(stmt, index, value);
					index += type.storeLength(index, value);

					if (nullable[i][j]) {
						type.store(stmt, index, value);
						index += type.storeLength(index, value);
					}
				}
			}
		} catch (final Exception e) {
			throw new DataStoreException(table.getStructure(), e);
		}
	}

	@Override
	public <T extends DatabaseEntry> void
			prepareSelectSQL(final PreparedStatement stmt, final SQLQueryable<? extends T> table, final T data) throws SQLException {
		Objects.requireNonNull(stmt, "stmt is null.");
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(data, "data is null.");

		int index = 1;
		try {
			for (final ColumnData column : this.getPrimaryKeys(table)) {

				final StorageBinding storageBinding = column.getStorageBinding();
				final Object value = storageBinding.get(data);

				final ColumnType<Object, ?> type = column.getType();
				type.store(stmt, index, value);
				index += type.storeLength(index, value);
			}
		} catch (final Exception e) {
			throw new DataStoreException(table.getStructure(), e);
		}
	}

	@Override
	public <T extends DatabaseEntry> void prepareSelectUniqueSQL(
			final PreparedStatement stmt,
			final SQLQueryable<? extends T> table,
			final String[][] uniqueKeys,
			final boolean[][] nullable,
			final T data)
			throws SQLException {
		Objects.requireNonNull(stmt, "stmt is null.");
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(uniqueKeys, "uniqueKeys is null.");
		Objects.requireNonNull(nullable, "nullable is null.");

		if (uniqueKeys.length == 0) {
			throw new NoUniqueKeyException("No unique keys found.", null, table.getStructure());
		}

		try {
			int index = 1;

			for (int i = 0; i < uniqueKeys.length; i++) {
				final String[] keys = uniqueKeys[i];

				for (int j = 0; j < keys.length; j++) {
					final String column = keys[j];

					final ColumnData columnData = this.getColumnFor(table, column);
					final StorageBinding storage = columnData.getStorageBinding();
					final Object value = storage.get(data);
					final ColumnType<Object, ?> type = columnData.getType();

					type.store(stmt, index, value);
					index += type.storeLength(index, value);

					if (nullable[i][j]) {
						type.store(stmt, index, value);
						index += type.storeLength(index, value);
					}
				}
			}
		} catch (final Exception e) {
			throw new DataStoreException(table.getStructure(), e);
		}
	}

	@Override
	public <T extends DatabaseEntry> void
			prepareUpdateSQL(final PreparedStatement stmt, final AbstractDBTable<? extends T> table, final T data) throws SQLException {
		Objects.requireNonNull(stmt, "stmt is null.");
		Objects.requireNonNull(table, "table is null.");
		Objects.requireNonNull(data, "data is null.");

		int index = 1;
		try {
			for (final ColumnData column : this.getUpdateColumns(table)) {
				if (column.hasUpdateExpression() && !column.needsUpdateExpressionValue()) {
					continue;
				}

				final StorageBinding storageBinding = column.getStorageBinding();

				final Object value = storageBinding.get(data);
				final ColumnType<Object, ?> type = column.getType();

				type.store(stmt, index, value);
				index += type.storeLength(index, value);
			}

			for (final ColumnData column : this.getPrimaryKeys(table)) {
				final ColumnType<Object, ?> type = column.getType();

				final StorageBinding storageBinding = column.getStorageBinding();
				final Object value = storageBinding.get(data);

				type.store(stmt, index, value);
				index += type.storeLength(index, value);
			}
		} catch (final Exception e) {
			throw new DataStoreException(table.getStructure(), e);
		}
	}

	@Override
	public <T extends DatabaseEntry> String resolveSQLQualifiers(
			final SQLQueryable<? extends T> table,
			final String input,
			Map<String, String> data,
			final Function<String, Optional<String>> func) {
		Objects.requireNonNull(table, "table is null.");
		if (input == null) {
			return null;
		}
		if (input.trim().isEmpty()) {
			return "";
		}
		if (data == null) {
			data = new HashMap<>(1);
		}

		final Pattern pattern = Pattern.compile("\\{([^}]+)}");

		final Matcher matcher = pattern.matcher(input);
		final StringBuffer result = new StringBuffer();

		data.putIfAbsent(DatabaseEntryUtils.TABLE_NAME_KEY, table.getQualifiedName());

		final SQLQueryableStructure structure = table.getStructure();

		while (matcher.find()) {
			final String token = matcher.group(1);

			final String replacement;

			if (data.containsKey(token)) {
				replacement = data.get(token);
			} else if (token.startsWith(DatabaseEntryUtils.QUALIFIER_KEY)) {
				final String value = token.substring(DatabaseEntryUtils.QUALIFIER_KEY.length());
				replacement = this.structureVisitor.qualifiedName(value);
			} else if (token.startsWith(DatabaseEntryUtils.FUNCTION_KEY)) {
				final String value = token.substring(DatabaseEntryUtils.FUNCTION_KEY.length());
				replacement = this.functionResolver.apply(value);
			} else if (token.startsWith(DatabaseEntryUtils.PROPERTY_KEY)) {
				final String[] tokens = token.split(":");
				final String key = tokens[1];
				final String default_ = tokens.length > 2 ? tokens[2] : null;
				if (structure.hasHint(key)) {
					replacement = structure.getHint(key);
				} else if (System.getProperties().containsKey(key)) {
					replacement = System.getProperty(key);
				} else if (System.getenv().containsKey(key)) {
					replacement = System.getenv().get(key);
				} else if (default_ != null) {
					replacement = default_;
				} else {
					throw new PropertyNotFoundException("No suitable property found with name: " + key, null, structure);
				}
			} else if (token.startsWith(DatabaseEntryUtils.PROPERTY_QUERYABLE_KEY)) {
				final String[] tokens = token.split(":");
				final String key = tokens[1];
				final String default_ = tokens.length > 2 ? tokens[2] : null;
				if (structure.hasHint(key)) {
					replacement = structure.getHint(key);
				} else if (default_ != null) {
					replacement = default_;
				} else {
					throw new PropertyNotFoundException("No suitable property found with name: " + key, null, structure);
				}
			} else if (token.startsWith(DatabaseEntryUtils.PROPERTY_DATABASE_KEY)) {
				final String[] tokens = token.split(":");
				final String key = tokens[1];
				final String default_ = tokens.length > 2 ? tokens[2] : null;
				final DatabaseStructure dbStructure = table.getDatabase().getStructure();
				if (dbStructure.hasHint(key)) {
					replacement = dbStructure.getHint(key);
				} else if (default_ != null) {
					replacement = default_;
				} else {
					throw new PropertyNotFoundException("No suitable property found with name: " + key, null, dbStructure);
				}
			} else if (token.startsWith(DatabaseEntryUtils.PROPERTY_SYSTEM_KEY)) {
				final String[] tokens = token.split(":");
				final String key = tokens[1];
				final String default_ = tokens.length > 2 ? tokens[2] : null;
				if (System.getProperties().containsKey(key)) {
					replacement = System.getProperty(key);
				} else if (default_ != null) {
					replacement = default_;
				} else {
					throw new PropertyNotFoundException("No suitable property found with name: " + key, null, structure);
				}
			} else if (token.startsWith(DatabaseEntryUtils.PROPERTY_ENVIRONMENT_KEY)) {
				final String[] tokens = token.split(":");
				final String key = tokens[1];
				final String default_ = tokens.length > 2 ? tokens[2] : null;
				if (System.getenv().containsKey(key)) {
					replacement = System.getenv().get(key);
				} else if (default_ != null) {
					replacement = default_;
				} else {
					throw new PropertyNotFoundException("No suitable property found with name: " + key, null, structure);
				}
			} else if (token.startsWith(DatabaseEntryUtils.MEMBER_KEY)) {
				final String[] tokens = token.split(":");
				switch (tokens.length) {
				case 2: {
					// local field
					replacement = this.getColumnForMember(structure, tokens[1]).getQualifiedName();
					break;
				}
				case 3: {
					// foreign field, by simple class name or defined name and field name
					final SQLQueryableStructure foreignStructure = table.getDatabase().getStructure().getSimpleName(tokens[1]);
					if (foreignStructure == null) {
						throw new NoMatchingStructureException("No SQLQueryable found bound to name: '" + tokens[1]
								+ "', use @DefinedName(...) or use the simple class name.", null, table.getDatabase().getStructure());
					}
					replacement = this.getColumnForMember(foreignStructure, tokens[2]).getQualifiedName();
					break;
				}
				case 4: {
					// foreign field, by simple class name and field name
					final Map<String, SQLQueryableStructure> foreignStructures = table.getDatabase()
							.getStructure()
							.getLinkedNames()
							.get(tokens[1]);
					if (foreignStructures == null) {
						throw new NoMatchingStructureException("No SQLQueryable found bound to simple class name: '" + tokens[1] + "'.",
								null,
								table.getDatabase().getStructure());
					}
					final SQLQueryableStructure foreignStructure = foreignStructures.get(tokens[2]);
					if (foreignStructure == null) {
						throw new NoMatchingStructureException("No SQLQueryable found bound to simple class name: '" + tokens[1]
								+ "' and name override: '" + tokens[2] + "'.", null, table.getDatabase().getStructure());
					}
					replacement = this.getColumnForMember(foreignStructure, tokens[3]).getQualifiedName();
					break;
				}
				default:
					throw new InvalidPlaceholderException(
							"Invalid input: '" + token + "', expected one of:\n * fieldName\n * simpleClassName:fieldName\n"
									+ " * definedName:fieldName\n * simpleClassName:nameOverride:fieldName");
				}
			} else if (token.startsWith(DatabaseEntryUtils.TABLE_KEY)) {
				final String[] tokens = token.split(":");
				switch (tokens.length) {
				case 2: {
					final SQLQueryableStructure foreignStructure = table.getDatabase().getStructure().getSimpleName(tokens[1]);
					replacement = foreignStructure.getQualifiedName();
					break;
				}
				case 3: {
					final Map<String, SQLQueryableStructure> foreignStructures = table.getDatabase()
							.getStructure()
							.getLinkedNames()
							.get(tokens[1]);
					if (foreignStructures == null) {
						throw new NoMatchingStructureException("No SQLQueryable found bound to simple class name: '" + tokens[1] + "'.",
								null,
								table.getDatabase().getStructure());
					}
					final SQLQueryableStructure foreignStructure = foreignStructures.get(tokens[2]);
					if (foreignStructure == null) {
						throw new NoMatchingStructureException("No SQLQueryable found bound to simple class name: '" + tokens[1]
								+ "' and name override: '" + tokens[2] + "'.", null, table.getDatabase().getStructure());
					}
					replacement = foreignStructure.getQualifiedName();
					break;
				}
				default: {
					throw new InvalidPlaceholderException("Invalid input: '" + token
							+ "', expected one of:\n * definedName\n * simpleClassName\n * simpleClassName:nameOverride:fieldName");
				}
				}
			} else {
				replacement = func.apply(token).orElseGet(() -> matcher.group(0));
			}

			matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
		}

		matcher.appendTail(result);

		return result.toString();
	}

	public List<Field> sortFields(final Field[] fields) {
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

	protected Method computeFactoryMethod(final Class<?> clazz) {
		for (final Method method : clazz.getDeclaredMethods()) {
			if (method.isAnnotationPresent(Factory.class) && Modifier.isStatic(method.getModifiers()) && method.getParameterCount() == 0) {
				if (!method.getReturnType().equals(clazz)) {
					throw new InvalidReturnTypeException(
							"Factory method returns wrong type: " + clazz.getName() + " returns " + method.getReturnType().getName());
				}
				return method;
			}
		}

		return null;
	}

	/**
	 * NOT OnUpdate, NOT PK, NOT Generated
	 */
	public <T extends DatabaseEntry> ColumnData[] getNonNullColumns(final SQLQueryable<? extends T> table) {
		return Arrays.stream(table.getStructure().getColumns())
				.filter(c -> !c.hasOnUpdate())
				.filter(c -> !c.isPrimaryKey())
				.filter(c -> !c.isGenerated())
				.toArray(ColumnData[]::new);
	}

	@Override
	public <T extends DatabaseEntry> ColumnData[] getPrimaryKeys(final SQLQueryable<? extends T> table) {
		return Arrays.stream(table.getStructure().getColumns()).filter(ColumnData::isPrimaryKey).toArray(ColumnData[]::new);
	}

	@Override
	public <T extends DatabaseEntry> Object[] getPrimaryKeyValues(final SQLQueryable<? extends T> table, final T data) {
		return Arrays.stream(table.getStructure().getColumns())
				.filter(ColumnData::isPrimaryKey)
				.map(c -> c.getStorageBinding().get(data))
				.toArray(Object[]::new);
	}

	@Override
	public <T extends DatabaseEntry> String[] getUpdateColumnsNames(final AbstractDBTable<? extends T> table) {
		return Arrays.stream(this.getUpdateColumns(table))
				.filter(c -> !c.hasUpdateExpression())
				.map(ColumnData::getLocalName)
				.toArray(String[]::new);
	}

	@Override
	public <T extends DatabaseEntry> String[] getUpdateColumnsExpr(final AbstractDBTable<? extends T> table) {
		return Arrays.stream(this.getUpdateColumns(table)).map(c -> {
			if (c.hasUpdateExpression()) {
				return c.getLocalQualifiedName() + " = "
						+ this.resolveSQLQualifiers(table,
								c.getStringHint(DefaultColumnHints.UPDATE_EXPR),
								PCUtils.hashMap(DatabaseEntryUtils.FIELD_NAME_KEY, c.getLocalQualifiedName()));
			} else {
				return c.getLocalQualifiedName() + " = ?";
			}
		}).toArray(String[]::new);
	}

	@Override
	@Deprecated
	public <T extends DatabaseEntry> ColumnData[] getUpdateGeneratedColumns(final AbstractDBTable<? extends T> table) {
		Objects.requireNonNull(table, "table is null");

		final List<ColumnData> generatedKeys = new ArrayList<>();

		for (final ColumnData columnData : table.getStructure().getColumns()) {
			if (columnData.isGenerated()) {
				generatedKeys.add(columnData);
			}
		}

		return generatedKeys.toArray(new ColumnData[0]);
	}

	@Override
	@Deprecated
	public <T extends DatabaseEntry> String[] getUpdateGeneratedColumnsNames(final AbstractDBTable<? extends T> table) {
		return Arrays.stream(this.getUpdateGeneratedColumns((AbstractDBTable<? extends T>) table))
				.map(ColumnData::getLocalName)
				.toArray(String[]::new);
	}

	public <T extends DatabaseEntry> ColumnData[] getInsertColumns(final AbstractDBTable<? extends T> table) {
		return Arrays.stream(table.getStructure().getColumns())
				.filter(c -> !c.isGenerated())
				.filter(c -> !c.isAutoIncrement())
				.toArray(ColumnData[]::new);
	}

	public <T extends DatabaseEntry> ColumnData[] getUpdateColumns(final AbstractDBTable<? extends T> table) {
		return Arrays.stream(table.getStructure().getColumns())
				.filter(c -> !c.isGenerated())
				.filter(c -> !c.isAutoIncrement())
				.filter(c -> !c.hasOnUpdate())
				.toArray(ColumnData[]::new);
	}

	@Override
	public <T extends DatabaseEntry> String getTruncateSQL(final AbstractDBTable<? extends T> table) {
		return this.structureVisitor.getTruncateSQL(table);
	}

	@Override
	public Map<String, Object> toMap() {
		final Map<String, Object> map = new HashMap<>();

		map.put("dbmsQualifierName", this.dbmsQualifierName);
		map.put("hintScanner", this.hintScanner);
		map.put("columnTypeProvider", this.columnTypeProvider);
		map.put("entryInstanceProvider", this.entryInstanceProvider);
		map.put("functionResolver", this.functionResolver);
		map.put("structureVisitor", this.structureVisitor);
		map.put("queryableHookManager", this.queryableHookManager);
		map.put("databaseScanner", this.databaseScanner);
		map.put("options", this.options);

		return map;
	}

}
