package lu.kbra.pclib.db.utils.impl;

import java.util.List;
import java.util.stream.Stream;

import lu.kbra.pclib.db.factory.QueryableFactory;
import lu.kbra.pclib.db.impl.SQLQueryable;

public interface QueryableFactoryProvider {

	List<QueryableFactory> getQueryableFactories();

	Stream<QueryableFactory> computeFactory(Class<? extends SQLQueryable<?>> type);

	default QueryableFactory getFactoryFor(final Class<? extends SQLQueryable<?>> type) {
		return this.computeFactory(type)
				.findFirst()
				.orElseThrow(() -> new IllegalStateException("No compatible queryable factory for " + type.getName()));
	}

}
