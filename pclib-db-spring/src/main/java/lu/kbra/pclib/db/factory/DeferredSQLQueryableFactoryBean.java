package lu.kbra.pclib.db.factory;

import java.beans.Introspector;
import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.beans.factory.config.DependencyDescriptor;
import org.springframework.core.MethodParameter;

import lu.kbra.pclib.db.impl.DeferredSQLQueryable;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.intercept.QueryMethodInterceptor;

public class DeferredSQLQueryableFactoryBean<T extends DeferredSQLQueryable<?>> implements FactoryBean<T> {

	private final AutowireCapableBeanFactory beanFactory;
	private final Class<T> repositoryClass;

	@Autowired
	public DeferredSQLQueryableFactoryBean(
			final Class<T> repositoryClass,
			final AutowireCapableBeanFactory beanFactory) {
		this.beanFactory = beanFactory;
		this.repositoryClass = repositoryClass;
	}

	@Deprecated
	public DeferredSQLQueryableFactoryBean(final Class<T> repositoryClass, final QueryMethodInterceptor interceptor,
			final AutowireCapableBeanFactory beanFactory) {
		this(repositoryClass, beanFactory);
	}

	@Override
	public T getObject() throws Exception {
		if (!Modifier.isAbstract(this.repositoryClass.getModifiers())) {
			throw new IllegalArgumentException("Repository class must be abstract to be proxied: " + this.repositoryClass);
		}

		final T dbProxy;

		if (this.repositoryClass.getDeclaredConstructors().length == 0) {
			throw new UnsupportedOperationException(this.repositoryClass + " doesn't define a constructor.");
		}
		final Constructor<?> ctor = this.repositoryClass.getDeclaredConstructors()[0];
		if (ctor == null || ctor.getParameterCount() == 0) {
			throw new UnsupportedOperationException(this.repositoryClass + " doesn't define a constructor.");
		} else {
			final Parameter[] params = ctor.getParameters();
			final Object[] args = new Object[params.length];

			for (int i = 0; i < params.length; i++) {
				final Parameter p = params[i];
				final Type genericType = p.getParameterizedType();

				if (genericType instanceof final ParameterizedType pt) {
					final Type arg = pt.getActualTypeArguments()[0];
					if (arg instanceof final Class<?> clazz && SQLQueryable.class.isAssignableFrom(clazz)) {
						args[i] = this.repositoryClass;
						continue;
					}
				}

				final DependencyDescriptor descriptor = new DependencyDescriptor(new MethodParameter(ctor, i), true) {
					@Override
					public Annotation[] getAnnotations() {
						return p.getAnnotations();
					}

					@Override
					public <A extends Annotation> A getAnnotation(final Class<A> annotationType) {
						return p.getAnnotation(annotationType);
					}
				};

				args[i] = this.beanFactory.resolveDependency(descriptor, null);
			}

			dbProxy = SpringQueryableFactorySupport.create(this.beanFactory, this.repositoryClass, ctor, args);
		}

		this.beanFactory.autowireBean(dbProxy);
		this.beanFactory.initializeBean(dbProxy, Introspector.decapitalize(this.repositoryClass.getSimpleName()));

		return dbProxy;
	}

	@Override
	public Class<?> getObjectType() {
		return this.repositoryClass;
	}

	@Override
	public boolean isSingleton() {
		return true;
	}

}
