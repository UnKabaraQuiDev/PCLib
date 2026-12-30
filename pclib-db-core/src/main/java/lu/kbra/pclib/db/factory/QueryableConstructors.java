package lu.kbra.pclib.db.factory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import lu.kbra.pclib.db.impl.ProxySQLQueryable;

public final class QueryableConstructors {

	private QueryableConstructors() {
	}

	public static boolean isConstructorMethod(final Method method) {
		return ProxySQLQueryable.METHOD_NAME.equals(method.getName()) && method.getReturnType() == void.class
				&& !Modifier.isStatic(method.getModifiers());
	}

	public static List<Method> getConstructorMethods(final Class<?> type) {
		final List<Method> methods = Arrays.stream(type.getMethods())
				.filter(QueryableConstructors::isConstructorMethod)
				.filter(method -> !method.isBridge() && !method.isSynthetic())
				.collect(Collectors.toList());
		if (methods.stream().anyMatch(method -> method.getDeclaringClass() != ProxySQLQueryable.class)) {
			methods.removeIf(method -> method.getDeclaringClass() == ProxySQLQueryable.class);
		}
		return methods;
	}

	public static Method getConstructorMethod(final Class<?> type) {
		final List<Method> methods = QueryableConstructors.getConstructorMethods(type);
		if (methods.size() > 1) {
			throw new IllegalArgumentException("Multiple constructor methods for " + type.getName() + "; select one explicitly.");
		}
		return methods.isEmpty() ? null : methods.get(0);
	}

	public static Constructor<?> getConstructor(final Class<?> superclass, final Method method) {
		final Class<?>[] parameters = method.getParameterTypes();
		try {
			final Constructor<?> exact = superclass.getDeclaredConstructor(parameters);
			if (!Modifier.isPrivate(exact.getModifiers())) {
				return exact;
			}
		} catch (final NoSuchMethodException ignored) {
		}
		final List<Constructor<?>> matches = Arrays.stream(superclass.getDeclaredConstructors())
				.filter(constructor -> !Modifier.isPrivate(constructor.getModifiers()))
				.filter(constructor -> QueryableConstructors.compatible(parameters, constructor.getParameterTypes()))
				.collect(Collectors.toList());
		if (matches.size() != 1) {
			throw new IllegalArgumentException("Expected exactly one compatible constructor in " + superclass.getName() + " for " + method
					+ "; found " + matches.size());
		}
		return matches.get(0);
	}

	private static boolean compatible(final Class<?>[] declared, final Class<?>[] actual) {
		if (declared.length != actual.length) {
			return false;
		}
		for (int i = 0; i < declared.length; i++) {
			if (!declared[i].isAssignableFrom(actual[i]) && !actual[i].isAssignableFrom(declared[i])) {
				return false;
			}
		}
		return true;
	}

	public static void validate(final Class<?> type, final Constructor<?> constructor, final Object[] arguments) {
		if (!type.isInterface()) {
			return;
		}
		final List<Method> methods = QueryableConstructors.getConstructorMethods(type);
		if (!methods.isEmpty() && methods.stream()
				.noneMatch(method -> QueryableConstructors.getConstructor(constructor.getDeclaringClass(), method).equals(constructor)
						&& QueryableConstructors.accepts(method.getParameterTypes(), arguments))) {
			throw new IllegalArgumentException("Arguments do not match a declared constructor method on " + type.getName());
		}
	}

	private static boolean accepts(final Class<?>[] parameters, final Object[] arguments) {
		if (parameters.length != arguments.length) {
			return false;
		}
		for (int i = 0; i < parameters.length; i++) {
			if (arguments[i] == null ? parameters[i].isPrimitive() : !QueryableFactory.boxed(parameters[i]).isInstance(arguments[i])) {
				return false;
			}
		}
		return true;
	}
}
