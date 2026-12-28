package lu.kbra.pclib.db.utils.registry;

import java.util.AbstractMap.SimpleImmutableEntry;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

import lu.kbra.pclib.db.factory.QueryableFactory;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.utils.impl.QueryableFactoryProvider;

public class DefaultQueryableFactoryProvider implements QueryableFactoryProvider {

	protected final List<QueryableFactory> queryableFactories;

	public DefaultQueryableFactoryProvider() {
		this.queryableFactories = new CopyOnWriteArrayList<>();
	}

	public DefaultQueryableFactoryProvider(final List<QueryableFactory> queryableFactories) {
		this.queryableFactories = Objects.requireNonNull(queryableFactories, "queryableFactories");
	}

	@Override
	public List<QueryableFactory> getQueryableFactories() {
		return this.queryableFactories;
	}

	@Override
	public Stream<QueryableFactory> computeFactory(final Class<? extends SQLQueryable<?>> type) {
		Objects.requireNonNull(type, "type");
		return this.queryableFactories.stream()
				.map(factory -> new SimpleImmutableEntry<>(factory.eval(type), factory))
				.filter(entry -> entry.getKey() != null)
				.sorted(Comparator.comparing(SimpleImmutableEntry<Integer, QueryableFactory>::getKey).reversed())
				.map(Map.Entry::getValue);
	}

}
