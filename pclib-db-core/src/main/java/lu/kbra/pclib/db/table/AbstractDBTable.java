package lu.kbra.pclib.db.table;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import lu.kbra.pclib.db.base.Database;
import lu.kbra.pclib.db.domain.table.TableStructure;
import lu.kbra.pclib.db.domain.table.meta.DefaultQueryableHints;
import lu.kbra.pclib.db.exception.DBException;
import lu.kbra.pclib.db.exception.TooManyMatchingRowsException;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.utils.SQLQueryableHookManager;

/**
 * Unique operations match any of the selected {@link lu.kbra.pclib.db.annotations.entry.Unique}
 * group IDs. An empty selection uses all groups.
 */
public interface AbstractDBTable<T extends DatabaseEntry> extends SQLQueryable<T> {

	int clear() throws DBException;

	int countNotNull(T data) throws DBException;

	int countUniques(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	int countUniques(T data, int... groupIds) throws DBException;

	@Override
	boolean create() throws DBException;

	T delete(T data) throws DBException;

	Optional<T> deleteIfExists(T data) throws DBException;

	Optional<T> deleteUnique(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	Optional<T> deleteUnique(T data, int... groupIds) throws DBException;

	List<T> deleteUniques(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	List<T> deleteUniques(T data, int... groupIds) throws DBException;

	AbstractDBTable<T> drop() throws DBException;

	@Override
	boolean exists() throws DBException;

	boolean exists(T data) throws DBException;

	boolean existsUnique(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	boolean existsUnique(T data, int... groupIds) throws DBException;

	boolean existsUniques(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	boolean existsUniques(T data, int... groupIds) throws DBException;

	String[] getCreateSQL();

	@Override
	Map<String, Object> getCustomHints();

	@Override
	Database getDatabase();

	@Override
	TableStructure getStructure();

	void setTableStructure(TableStructure tableStructure);

	@Override
	SQLQueryableHookManager getQueryableHookManager();

	void setQueryableHookManager(SQLQueryableHookManager queryableHookManager);

	T insert(T data) throws DBException;

	T insertAndReload(T data) throws DBException;

	T load(T data) throws DBException;

	/**
	 * Returns a list of all the possible entries matching with the unique values of the input.
	 */
	List<T> loadByUnique(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	List<T> loadByUnique(T data, int... groupIds) throws DBException;

	/**
	 * Loads the only unique result, or throws an exception if none is found.
	 */
	T loadUnique(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	T loadUnique(T data, int... groupIds) throws DBException;

	/**
	 * Loads the only unique result, returns null if none is found and throws an exception if too many
	 * are available.
	 */
	Optional<T> loadUniqueIfExists(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	Optional<T> loadUniqueIfExists(T data, int... groupIds) throws DBException;

	Optional<T> loadIfExists(T data) throws DBException;

	/**
	 * Loads the first unique result, returns a the newly inserted instance if none is found and throws
	 * an exception if too many are available.
	 */
	T loadUniqueIfExistsElseInsert(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	T loadUniqueIfExistsElseInsert(T data, int... groupIds) throws DBException;

	/**
	 * Loads the first unique result, returns null if none is found and throws an exception if too many
	 * are available.
	 */
	T loadUniqueIfExistsElseInsertAndReload(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	T loadUniqueIfExistsElseInsertAndReload(T data, int... groupIds) throws DBException;

	int truncate() throws DBException;

	T update(T data) throws DBException;

	T updateAndReload(T data) throws DBException;

	Optional<T> updateAndReloadIfExists(final T data);

	T updateAndReloadIfExistsElseInsert(final T data);

	T updateAndReloadIfExistsElseInsertAndReload(final T data);

	Optional<T> updateIfExists(final T data);

	T updateIfExistsElseInsert(final T data);

	T updateIfExistsElseInsertAndReload(final T data);

	<C extends Collection<T>> C insertAll(C datas) throws DBException;

	<C extends Collection<T>> C insertAndReloadAll(C datas) throws DBException;

	<C extends Collection<T>> C deleteAll(C datas) throws DBException;

	<C extends Collection<T>> C updateAll(C datas) throws DBException;

	<C extends Collection<T>> C updateAndReloadAll(C datas) throws DBException;

	<C extends Collection<T>> C loadAll(C datas) throws DBException;

	<C extends Collection<T>> C loadAllUnique(C datas) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	<C extends Collection<T>> C loadAllUnique(C datas, int... groupIds) throws DBException;

	<C extends Collection<T>, D extends Collection<T>> D loadAllByUnique(C datas, Supplier<D> supplier) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	<C extends Collection<T>, D extends Collection<T>> D loadAllByUnique(C datas, Supplier<D> supplier, int... groupIds) throws DBException;

	<C extends Collection<T>, D extends Collection<T>> D loadAllIfExists(C datas, Supplier<D> supplier) throws DBException;

	<C extends Collection<T>, D extends Collection<T>> D deleteAllIfExists(C datas, Supplier<D> supplier) throws DBException;

	<C extends Collection<T>, D extends Collection<T>> D filterExists(C datas, Supplier<D> supplier) throws DBException;

	/**
	 * @returns rows from @param datas only if they match {@code == 1} unique rows
	 * @throws TooManyMatchingRowsException if a row matches {@code > 1} unique rows
	 */
	<C extends Collection<T>, D extends Collection<T>> D filterExistsUnique(C datas, Supplier<D> supplier) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	<C extends Collection<T>, D extends Collection<T>> D filterExistsUnique(C datas, Supplier<D> supplier, int... groupIds)
			throws DBException;

	/**
	 * @returns rows from @param datas only if they match {@code > 0} unique rows
	 */
	<C extends Collection<T>, D extends Collection<T>> D filterExistsByUnique(C datas, Supplier<D> supplier) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	<C extends Collection<T>, D extends Collection<T>> D filterExistsByUnique(C datas, Supplier<D> supplier, int... groupIds)
			throws DBException;

	/**
	 * Loads the first pk result, returns a the newly inserted instance if none is found
	 */
	T loadIfExistsElseInsert(final T data) throws DBException;

	default String getTableId() {
		return this.getStructure().getStringHint(DefaultQueryableHints.TABLE_ID);
	}

}
