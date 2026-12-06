
package lu.kbra.pclib.db.factory;

import java.beans.Introspector;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.beans.factory.config.DependencyDescriptor;
import org.springframework.core.MethodParameter;

import lu.kbra.pclib.db.base.DeferredDatabase;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.intercept.QueryMethodInterceptor;
import lu.kbra.pclib.db.table.AbstractDBTable;
import lu.kbra.pclib.db.view.AbstractDBView;

public class AbstractSQLQueryableFactoryBean<T extends SQLQueryable<?>> implements FactoryBean<T> {

	private final AutowireCapableBeanFactory beanFactory;
	private final Class<T> repositoryClass;

	@Autowired
	public AbstractSQLQueryableFactoryBean(
			final Class<T> repositoryClass,
			final AutowireCapableBeanFactory beanFactory) {
		this.beanFactory = beanFactory;
		this.repositoryClass = repositoryClass;
	}

	@Deprecated
	public AbstractSQLQueryableFactoryBean(final Class<T> repositoryClass, final QueryMethodInterceptor interceptor,
			final AutowireCapableBeanFactory beanFactory) {
		this(repositoryClass, beanFactory);
	}

	@Override
	@SuppressWarnings({ "unchecked", "rawtypes" })
	public T getObject() throws Exception {
		final boolean isView = AbstractDBView.class.isAssignableFrom(this.repositoryClass);
		final boolean isTable = AbstractDBTable.class.isAssignableFrom(this.repositoryClass);

		if (!isView && !isTable) {
			throw new IllegalArgumentException(
					"Repository class must implement AbstractDBView or AbstractDBTable: " + this.repositoryClass.getName());
		}

		final Method constr = QueryableConstructors.getConstructorMethod(this.repositoryClass);
		final Object[] args;
		if (constr == null) {
			args = new Object[] { this.beanFactory.getBean(DeferredDatabase.class) };
		} else {
			final Parameter[] params = constr.getParameters();
			args = new Object[params.length];
			for (int i = 0; i < params.length; i++) {
				final Type genericType = params[i].getParameterizedType();
				if (genericType instanceof final ParameterizedType pt) {
					final Type arg = pt.getActualTypeArguments()[0];
					if (arg instanceof final Class<?> clazz && SQLQueryable.class.isAssignableFrom(clazz)) {
						args[i] = this.repositoryClass;
						continue;
					}
				}
				args[i] = this.beanFactory.resolveDependency(new DependencyDescriptor(new MethodParameter(constr, i), true), null);
			}
		}

		final T proxy = SpringQueryableFactorySupport.create(this.beanFactory, this.repositoryClass, args);

		this.beanFactory.autowireBean(proxy);
		this.beanFactory.initializeBean(proxy, Introspector.decapitalize(this.repositoryClass.getSimpleName()));

		return proxy;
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
