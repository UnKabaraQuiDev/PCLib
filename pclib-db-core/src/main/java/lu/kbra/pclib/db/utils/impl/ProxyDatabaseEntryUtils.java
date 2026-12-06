package lu.kbra.pclib.db.utils.impl;

public interface ProxyDatabaseEntryUtils extends DatabaseEntryUtils {

	QueryFunctionProvider getQueryFunctionProvider();

	QueryableFactoryProvider getQueryableFactoryProvider();

	void setQueryableFactoryProvider(QueryableFactoryProvider queryableFactoryProvider);


	default boolean isProxyEnabled() {
		return false;
	}

	default void setProxyEnabled(final boolean enabled) {
		if (enabled) {
			throw new UnsupportedOperationException("This DatabaseEntryUtils does not support runtime queryable proxies.");
		}
	}


}
