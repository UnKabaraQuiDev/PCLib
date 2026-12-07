package lu.kbra.pclib.db.factory;

import static net.bytebuddy.matcher.ElementMatchers.isDeclaredBy;
import static net.bytebuddy.matcher.ElementMatchers.isFinal;
import static net.bytebuddy.matcher.ElementMatchers.isVirtual;
import static net.bytebuddy.matcher.ElementMatchers.named;
import static net.bytebuddy.matcher.ElementMatchers.none;
import static net.bytebuddy.matcher.ElementMatchers.not;
import static net.bytebuddy.matcher.ElementMatchers.returns;
import static net.bytebuddy.matcher.ElementMatchers.takesArguments;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.UUID;

import lu.kbra.pclib.db.domain.table.meta.DefaultQueryableHints;
import lu.kbra.pclib.db.impl.ProxySQLQueryable;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.intercept.QueryMethodDispatcher;
import lu.kbra.pclib.db.intercept.QueryMethodProxy;
import lu.kbra.pclib.db.table.AbstractDBTable;
import lu.kbra.pclib.db.table.DatabaseTable;
import lu.kbra.pclib.db.view.AbstractDBView;
import lu.kbra.pclib.db.view.DatabaseView;

import net.bytebuddy.ByteBuddy;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.dynamic.DynamicType;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.dynamic.scaffold.subclass.ConstructorStrategy;
import net.bytebuddy.implementation.ExceptionMethod;
import net.bytebuddy.implementation.FieldAccessor;
import net.bytebuddy.implementation.MethodDelegation;
import net.bytebuddy.implementation.bind.annotation.AllArguments;
import net.bytebuddy.implementation.bind.annotation.FieldValue;
import net.bytebuddy.implementation.bind.annotation.Origin;
import net.bytebuddy.implementation.bind.annotation.RuntimeType;
import net.bytebuddy.matcher.ElementMatcher;

public class ByteBuddyQueryableFactory implements QueryableFactory {

	private static final String DISPATCHER = "pclibQueryMethodDispatcher";

	private static final ClassValue<Class<?>> PROXY_CLASSES = new ClassValue<Class<?>>() {
		@Override
		protected Class<?> computeValue(final Class<?> type) {
			return generate(type);
		}
	};

	private static Class<?> superclass(final Class<?> type) {
		if (!type.isInterface()) {
			return type;
		}
		if (AbstractDBView.class.isAssignableFrom(type)) {
			return DatabaseView.class;
		}
		if (AbstractDBTable.class.isAssignableFrom(type)) {
			return DatabaseTable.class;
		}
		throw new IllegalArgumentException("Queryable interface must implement AbstractDBTable or AbstractDBView: " + type);
	}

	@Override
	public Integer eval(final Class<? extends SQLQueryable<?>> type) {
		return Modifier.isAbstract(type.getModifiers())
				&& (AbstractDBTable.class.isAssignableFrom(type) || AbstractDBView.class.isAssignableFrom(type)) ? DEFAULT_MATCH_SCORE
						: EXCLUDE;
	}

	@Override
	public Class<?> getConstructorClass(final Class<? extends SQLQueryable<?>> type) {
		return superclass(type);
	}

	private static Class<?> generate(final Class<?> type) {
		if (!AbstractDBTable.class.isAssignableFrom(type) && !AbstractDBView.class.isAssignableFrom(type)) {
			throw new IllegalArgumentException("Queryable must implement AbstractDBTable or AbstractDBView: " + type);
		}
		final Map<String, Method> methods = QueryMethodDispatcher.queryMethods(type);
		ElementMatcher.Junction<MethodDescription> matcher = none();
		for (final Method method : methods.values()) {
			final int modifiers = method.getModifiers();
			if (Modifier.isPrivate(modifiers) || Modifier.isStatic(modifiers) || Modifier.isFinal(modifiers)) {
				continue;
			}
			matcher = matcher.or(named(method.getName()).and(takesArguments(method.getParameterTypes())));
		}
		DynamicType.Builder<?> builder = new ByteBuddy().subclass(superclass(type), ConstructorStrategy.Default.IMITATE_SUPER_CLASS_OPENING)
				.name(type.getName() + "$PCLibProxy$" + UUID.randomUUID().toString().replace("-", ""));
		if (type.isInterface()) {
			builder = builder.implement(type);
		}
		if (type.isInterface()) {
			builder = builder.method(isVirtual().and(named(ProxySQLQueryable.METHOD_NAME)).and(returns(void.class)))
					.intercept(ExceptionMethod.throwing(UnsupportedOperationException.class,
							"Queryable constructor methods are declarations only."));
		}
		return builder.implement(QueryMethodProxy.class)
				.defineField(DISPATCHER, QueryMethodDispatcher.class, Modifier.PRIVATE)
				.method(isDeclaredBy(QueryMethodProxy.class))
				.intercept(FieldAccessor.ofField(DISPATCHER))
				.method(isVirtual().and(not(isFinal())).and(matcher))
				.intercept(MethodDelegation.to(Interceptor.class))
				.make()
				.load(type.getClassLoader(), ClassLoadingStrategy.Default.INJECTION)
				.getLoaded();
	}

	@Override
	public <T extends SQLQueryable<?>> T create(final Class<T> type, final Constructor<?> constructor, final Object... arguments) {
		if (constructor.getDeclaringClass() != superclass(type)) {
			throw new IllegalArgumentException("Constructor does not belong to the queryable superclass: " + constructor);
		}
		QueryableConstructors.validate(type, constructor, arguments);
		final Class<?> proxyClass = PROXY_CLASSES.get(type);
		try {
			final T proxy = type
					.cast(QueryableFactory.instantiate(proxyClass.getDeclaredConstructor(constructor.getParameterTypes()), arguments));
			proxy.getCustomHints().put(DefaultQueryableHints.TARGET_CLASS, type);
			((QueryMethodProxy) proxy).setQueryMethodDispatcher(new QueryMethodDispatcher());
			return proxy;
		} catch (final NoSuchMethodException e) {
			throw new IllegalArgumentException("Cannot proxy constructor " + constructor, e);
		}
	}

	public static class Interceptor {
		@RuntimeType
		public static Object intercept(
				@FieldValue(DISPATCHER) final QueryMethodDispatcher dispatcher,
				@Origin final Method method,
				@AllArguments final Object[] arguments) {
			if (dispatcher == null) {
				throw new IllegalStateException("Query method invoked before the proxy constructor finished: " + method);
			}
			return dispatcher.invoke(method, arguments);
		}
	}
}
