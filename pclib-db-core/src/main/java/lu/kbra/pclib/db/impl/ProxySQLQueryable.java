package lu.kbra.pclib.db.impl;

import lu.kbra.pclib.db.base.Database;

public interface ProxySQLQueryable<T extends DatabaseEntry> extends SQLQueryable<T> {

	String METHOD_NAME = "ctor";

	default void ctor(final Database db) {
		throw new UnsupportedOperationException("Queryable constructor methods are declarations only.");
	}

}
