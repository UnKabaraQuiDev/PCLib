package lu.kbra.pclib.db.factory;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import lu.kbra.pclib.db.impl.SQLQueryable;

public interface QueryableFactory {

	Integer DEFAULT_MATCH_SCORE = 50;
	Integer PERFECT_MATCH_SCORE = 200;
	Integer EXCLUDE = null;

	default Integer eval(final Class<? extends SQLQueryable<?>> type) {
		return Modifier.isAbstract(type.getModifiers()) ? QueryableFactory.DEFAULT_MATCH_SCORE : QueryableFactory.EXCLUDE;
	}

	QueryableFactory REFLECTIVE = new QueryableFactory() {
		@Override
		public Integer eval(final Class<? extends SQLQueryable<?>> type) {
			return Modifier.isAbstract(type.getModifiers()) ? QueryableFactory.EXCLUDE : QueryableFactory.DEFAULT_MATCH_SCORE;
		}

		@Override
		public <T extends SQLQueryable<?>> T create(final Class<T> type, final Constructor<?> constructor, final Object... arguments) {
			return type.cast(QueryableFactory.instantiate(constructor, arguments));
		}
	};

	default Class<?> getConstructorClass(final Class<? extends SQLQueryable<?>> type) {
		return type;
	}

	default List<Constructor<?>> getConstructors(final Class<? extends SQLQueryable<?>> type) {
		final Class<?> superclass = this.getConstructorClass(type);
		if (type.isInterface()) {
			final List<Method> methods = QueryableConstructors.getConstructorMethods(type);
			if (!methods.isEmpty()) {
				return methods.stream()
						.map(method -> QueryableConstructors.getConstructor(superclass, method))
						.distinct()
						.collect(Collectors.toList());
			}
		}
		return Arrays.stream(superclass.getDeclaredConstructors())
				.filter(constructor -> !Modifier.isPrivate(constructor.getModifiers()))
				.collect(Collectors.toList());
	}

	default <T extends SQLQueryable<?>> T create(final Class<T> type, final Object... arguments) {
		final List<Constructor<?>> matches = new ArrayList<>();
		for (final Constructor<?> constructor : this.getConstructors(type)) {
			if (Modifier.isPrivate(constructor.getModifiers()) || constructor.getParameterCount() != arguments.length) {
				continue;
			}
			final Class<?>[] parameters = constructor.getParameterTypes();
			boolean matchesArguments = true;
			for (int i = 0; i < parameters.length; i++) {
				if (arguments[i] == null ? parameters[i].isPrimitive() : !QueryableFactory.boxed(parameters[i]).isInstance(arguments[i])) {
					matchesArguments = false;
					break;
				}
			}
			if (matchesArguments) {
				matches.add(constructor);
			}
		}
		if (matches.size() != 1) {
			throw new IllegalArgumentException("Expected exactly one matching constructor for " + type.getName() + "; found "
					+ matches.size() + ". Pass the constructor explicitly.");
		}
		return this.create(type, matches.get(0), arguments);
	}

	<T extends SQLQueryable<?>> T create(Class<T> type, Constructor<?> constructor, Object... arguments);

	static Object instantiate(final Constructor<?> constructor, final Object... arguments) {
		try {
			constructor.setAccessible(true);
			return constructor.newInstance(arguments);
		} catch (final InvocationTargetException e) {
			final Throwable cause = e.getCause();
			if (cause instanceof RuntimeException) {
				throw (RuntimeException) cause;
			}
			if (cause instanceof Error) {
				throw (Error) cause;
			}
			throw new IllegalStateException("Constructor failed: " + constructor, cause);
		} catch (final ReflectiveOperationException e) {
			throw new IllegalStateException("Cannot instantiate queryable: " + constructor, e);
		}
	}

	static Class<?> boxed(final Class<?> type) {
		if (type == boolean.class) {
			return Boolean.class;
		}
		if (type == byte.class) {
			return Byte.class;
		}
		if (type == short.class) {
			return Short.class;
		}
		if (type == char.class) {
			return Character.class;
		}
		if (type == int.class) {
			return Integer.class;
		}
		if (type == long.class) {
			return Long.class;
		}
		if (type == float.class) {
			return Float.class;
		}
		if (type == double.class) {
			return Double.class;
		}
		return type;
	}

}
