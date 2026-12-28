package lu.kbra.pclib.db.intercept;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

import lu.kbra.pclib.db.annotations.query.Query;
import lu.kbra.pclib.db.domain.query.QueryStructure;
import lu.kbra.pclib.db.exception.DBException;
import lu.kbra.pclib.db.exception.QueryMethodException;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.utils.impl.ProxyDatabaseEntryUtils;
import lu.kbra.pclib.db.utils.impl.QueryFunctionProvider;

public class QueryMethodDispatcher {

	private volatile Map<String, CompiledQuery> queries;

	private static final class CompiledQuery {
		final QueryStructure structure;
		final Function<Object[], ?> function;

		CompiledQuery(final QueryStructure structure, final Function<Object[], ?> function) {
			this.structure = structure;
			this.function = function;
		}
	}

	public static String signature(final Method method) {
		return method.getName() + Arrays.toString(method.getParameterTypes());
	}

	public static Map<String, Method> queryMethods(final Class<?> type) {
		final Map<String, Method> methods = new LinkedHashMap<>();
		QueryMethodDispatcher.collect(type, methods);
		methods.values().removeIf(method -> !method.isAnnotationPresent(Query.class));
		return methods;
	}

	private static void collect(final Class<?> type, final Map<String, Method> methods) {
		if (type == null) {
			return;
		}
		for (final Method method : type.getDeclaredMethods()) {
			if (!method.isBridge() && !method.isSynthetic()) {
				methods.putIfAbsent(QueryMethodDispatcher.signature(method), method);
			}
		}
		QueryMethodDispatcher.collect(type.getSuperclass(), methods);
		for (final Class<?> iface : type.getInterfaces()) {
			QueryMethodDispatcher.collect(iface, methods);
		}
	}

	public synchronized void build(final SQLQueryable<?> delegate) {
		if (delegate.getStructure() == null) {
			throw new IllegalStateException("Scan the database before building query methods.");
		}
		if (!(delegate.getDatabaseEntryUtils() instanceof ProxyDatabaseEntryUtils)) {
			throw new IllegalArgumentException("Delegate must use ProxyDatabaseEntryUtils: " + delegate.getTargetClass());
		}
		final QueryFunctionProvider provider = ((ProxyDatabaseEntryUtils) delegate.getDatabaseEntryUtils()).getQueryFunctionProvider();
		final Map<String, CompiledQuery> compiled = new HashMap<>();
		for (final Method method : QueryMethodDispatcher.queryMethods(delegate.getTargetClass()).values()) {
			if (Modifier.isStatic(method.getModifiers()) || Modifier.isPrivate(method.getModifiers())
					|| Modifier.isFinal(method.getModifiers())) {
				continue;
			}
			final QueryStructure structure = provider.buildMethodQueryStructure(delegate, new HashMap<>(), method);
			compiled.put(QueryMethodDispatcher.signature(method),
					new CompiledQuery(structure, provider.buildMethodQueryFunction(delegate, method, structure)));
		}
		this.queries = compiled;
	}

	public Object invoke(final Method method, final Object[] arguments) {
		final Map<String, CompiledQuery> compiled = this.queries;
		if (compiled == null) {
			throw new IllegalStateException(
					"Query methods have not been initialized. Register the queryable and scan the database first: " + method);
		}
		final CompiledQuery query = compiled.get(QueryMethodDispatcher.signature(method));
		if (query == null) {
			throw new IllegalStateException("No compiled query for " + method);
		}
		try {
			return query.function.apply(arguments);
		} catch (final DBException e) {
			throw e;
		} catch (final Exception e) {
			throw new QueryMethodException(method.toString(), null, query.structure, e);
		}
	}
}
