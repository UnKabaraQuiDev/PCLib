package lu.kbra.pclib.db.view;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import lu.kbra.pclib.db.base.Database;
import lu.kbra.pclib.db.domain.view.ViewStructure;
import lu.kbra.pclib.db.exception.DBException;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.utils.SQLQueryableHookManager;

/**
 * Unique operations match any of the selected {@link lu.kbra.pclib.db.annotations.entry.Unique}
 * group IDs. An empty selection uses all groups.
 */
public interface AbstractDBView<T extends DatabaseEntry> extends SQLQueryable<T> {

	@Override
	boolean create() throws DBException;

	AbstractDBView<T> drop() throws DBException;

	@Override
	boolean exists() throws DBException;

	String[] getCreateSQL();

	@Override
	Map<String, Object> getCustomHints();

	@Override
	Database getDatabase();

	@Override
	ViewStructure getStructure();

	void setViewStructure(ViewStructure viewStructure);

	@Override
	SQLQueryableHookManager getQueryableHookManager();

	void setQueryableHookManager(SQLQueryableHookManager queryableHookManager);

	int countNotNull(T data) throws DBException;

	int countUniques(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	int countUniques(T data, int... groupIds) throws DBException;

	T load(T data) throws DBException;

	Optional<T> loadIfExists(T data) throws DBException;

	T loadUnique(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	T loadUnique(T data, int... groupIds) throws DBException;

	List<T> loadByUnique(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	List<T> loadByUnique(T data, int... groupIds) throws DBException;

	Optional<T> loadUniqueIfExists(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	Optional<T> loadUniqueIfExists(T data, int... groupIds) throws DBException;

	boolean exists(T data) throws DBException;

	boolean existsUnique(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	boolean existsUnique(T data, int... groupIds) throws DBException;

	boolean existsUniques(T data) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	boolean existsUniques(T data, int... groupIds) throws DBException;

	<C extends Collection<T>> C loadAll(final C data) throws DBException;

	<C extends Collection<T>, D extends Collection<T>> D loadIfExists(C datas, Supplier<D> supplier) throws DBException;

	<C extends Collection<T>, D extends Collection<T>> D filterExists(C datas, Supplier<D> supplier) throws DBException;

	<C extends Collection<T>, D extends Collection<T>> D filterExistsUnique(C datas, Supplier<D> supplier) throws DBException;

	/** @param groupIds unique group IDs to match; empty selects all groups. */
	<C extends Collection<T>, D extends Collection<T>> D filterExistsUnique(C datas, Supplier<D> supplier, int... groupIds)
			throws DBException;

}
