package lu.kbra.pclib.db.factory;

import java.lang.reflect.Constructor;

import org.springframework.beans.factory.config.AutowireCapableBeanFactory;

import lu.kbra.pclib.db.base.Database;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.utils.impl.DatabaseEntryUtils;

final class SpringQueryableFactorySupport {

	private SpringQueryableFactorySupport() {
	}

	static <T extends SQLQueryable<?>> T create(
			final AutowireCapableBeanFactory beanFactory,
			final Class<T> type,
			final Constructor<?> constructor,
			final Object[] arguments) {
		return resolveUtils(beanFactory, type, arguments).createQueryable(type, constructor, arguments);
	}

	static <T extends SQLQueryable<?>> T
			create(final AutowireCapableBeanFactory beanFactory, final Class<T> type, final Object[] arguments) {
		return resolveUtils(beanFactory, type, arguments).createQueryable(type, arguments);
	}

	private static DatabaseEntryUtils
			resolveUtils(final AutowireCapableBeanFactory beanFactory, final Class<?> type, final Object[] arguments) {
		DatabaseEntryUtils utils = null;
		for (final Object argument : arguments) {
			final DatabaseEntryUtils candidate;
			if (argument instanceof Database) {
				candidate = ((Database) argument).getDatabaseEntryUtils();
			} else if (argument instanceof DatabaseEntryUtils) {
				candidate = (DatabaseEntryUtils) argument;
			} else {
				continue;
			}
			if (utils != null && utils != candidate) {
				throw new IllegalArgumentException("Ambiguous DatabaseEntryUtils for " + type.getName());
			}
			utils = candidate;
		}
		if (utils == null) {
			utils = beanFactory.getBean(DatabaseEntryUtils.class);
		}
		return utils;
	}
}
