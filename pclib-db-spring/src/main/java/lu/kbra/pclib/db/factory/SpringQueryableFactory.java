package lu.kbra.pclib.db.factory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.Objects;

import org.springframework.cglib.proxy.Callback;
import org.springframework.cglib.proxy.Enhancer;
import org.springframework.cglib.proxy.MethodInterceptor;

import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.intercept.QueryMethodInterceptor;
import lu.kbra.pclib.db.table.AbstractDBTable;
import lu.kbra.pclib.db.table.DeferredDatabaseTable;
import lu.kbra.pclib.db.view.AbstractDBView;
import lu.kbra.pclib.db.view.DeferredDatabaseView;

public class SpringQueryableFactory implements QueryableFactory {

	private final QueryMethodInterceptor interceptor;

	public SpringQueryableFactory(final QueryMethodInterceptor interceptor) {
		this.interceptor = Objects.requireNonNull(interceptor, "interceptor");
	}

	@Override
	public Integer eval(final Class<? extends SQLQueryable<?>> type) {
		if (!Modifier.isAbstract(type.getModifiers())) {
			return EXCLUDE;
		}
		final Class<?> superclass = this.getConstructorClass(type);
		return DeferredDatabaseView.class.isAssignableFrom(superclass) || DeferredDatabaseTable.class.isAssignableFrom(superclass)
				? DEFAULT_MATCH_SCORE
				: EXCLUDE;
	}

	@Override
	public Class<?> getConstructorClass(final Class<? extends SQLQueryable<?>> type) {
		if (type.isInterface()) {
			if (AbstractDBView.class.isAssignableFrom(type)) {
				return DeferredDatabaseView.class;
			}
			if (AbstractDBTable.class.isAssignableFrom(type)) {
				return DeferredDatabaseTable.class;
			}
		}
		return type;
	}

	@Override
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public <T extends SQLQueryable<?>> T create(final Class<T> type, final Constructor<?> constructor, final Object... arguments) {
		if (!Modifier.isAbstract(type.getModifiers())) {
			throw new IllegalArgumentException("Repository class must be abstract to be proxied: " + type);
		}
		final Class<?> superclass = this.getConstructorClass(type);
		if (!DeferredDatabaseView.class.isAssignableFrom(superclass) && !DeferredDatabaseTable.class.isAssignableFrom(superclass)) {
			throw new IllegalArgumentException("Repository must extend DeferredDatabase(View|Table): " + type);
		}
		if (constructor.getDeclaringClass() != superclass) {
			throw new IllegalArgumentException("Invalid repository constructor: " + constructor);
		}
		QueryableConstructors.validate(type, constructor, arguments);
		final Enhancer enhancer = new Enhancer();
		enhancer.setSuperclass(superclass);
		if (type.isInterface()) {
			enhancer.setInterfaces(new Class<?>[] { type });
			final MethodInterceptor constructorInterceptor = (object, method, args, proxy) -> {
				throw new UnsupportedOperationException("Queryable constructor methods are declarations only.");
			};
			enhancer.setCallbacks(new Callback[] { this.interceptor, constructorInterceptor });
			enhancer.setCallbackFilter(method -> QueryableConstructors.isConstructorMethod(method) ? 1 : 0);
		} else {
			enhancer.setCallback(this.interceptor);
		}
		final T proxy = type.cast(enhancer.create(constructor.getParameterTypes(), arguments));
		if (proxy instanceof DeferredDatabaseView) {
			((DeferredDatabaseView) proxy).init(type, this.interceptor);
		} else {
			((DeferredDatabaseTable) proxy).init(null, type, this.interceptor);
		}
		return proxy;
	}
}
