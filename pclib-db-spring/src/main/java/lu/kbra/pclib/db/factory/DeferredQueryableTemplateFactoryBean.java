package lu.kbra.pclib.db.factory;

import java.beans.Introspector;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.beans.factory.config.DependencyDescriptor;
import org.springframework.core.MethodParameter;

import lu.kbra.pclib.db.domain.table.meta.DefaultQueryableHints;
import lu.kbra.pclib.db.impl.DeferredSQLQueryable;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.intercept.QueryMethodInterceptor;
import lu.kbra.pclib.db.utils.QueryableTemplate;

public class DeferredQueryableTemplateFactoryBean<T extends DeferredSQLQueryable<?>> implements FactoryBean<T> {

	private final AutowireCapableBeanFactory beanFactory;
	private final Class<T> repositoryClass;
	private final QueryableTemplate template;

	@Autowired
	public DeferredQueryableTemplateFactoryBean(final AutowireCapableBeanFactory beanFactory, final QueryableTemplate template) {
		this.beanFactory = beanFactory;
		this.template = template;
		this.repositoryClass = this.template.<Class<T>>getHint(DefaultQueryableHints.TARGET_CLASS);
	}

	@Deprecated
	public DeferredQueryableTemplateFactoryBean(
			final AutowireCapableBeanFactory beanFactory,
			final QueryableTemplate template,
			final QueryMethodInterceptor interceptor) {
		this(beanFactory, template);
	}

	@Override
	public T getObject() throws Exception {
		if (!Modifier.isAbstract(this.repositoryClass.getModifiers())) {
			throw new IllegalArgumentException("Repository class must be abstract to be proxied: " + this.repositoryClass);
		}

		final T dbProxy;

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

				final DependencyDescriptor desc = new DependencyDescriptor(new MethodParameter(ctor, i), true);
				final Qualifier qual = p.getAnnotation(Qualifier.class);
				final String name = qual != null ? qual.value() : null;
				args[i] = this.beanFactory.resolveDependency(desc, name);
			}

			dbProxy = SpringQueryableFactorySupport.create(this.beanFactory, this.repositoryClass, ctor, args);
		}

		dbProxy.getCustomHints().putAll(this.template.getHints());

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
