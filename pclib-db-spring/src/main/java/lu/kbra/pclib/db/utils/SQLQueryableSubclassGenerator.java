package lu.kbra.pclib.db.utils;

import static javax.lang.model.element.Modifier.PRIVATE;
import static javax.lang.model.element.Modifier.PROTECTED;
import static javax.lang.model.element.Modifier.PUBLIC;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;
import org.springframework.aot.generate.GeneratedClass;
import org.springframework.aot.generate.GenerationContext;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.javapoet.AnnotationSpec;
import org.springframework.javapoet.ClassName;
import org.springframework.javapoet.CodeBlock;
import org.springframework.javapoet.FieldSpec;
import org.springframework.javapoet.MethodSpec;
import org.springframework.javapoet.ParameterSpec;
import org.springframework.javapoet.ParameterizedTypeName;
import org.springframework.javapoet.TypeName;
import org.springframework.javapoet.TypeSpec;
import org.springframework.javapoet.TypeVariableName;

import lu.kbra.pclib.PCUtils;
import lu.kbra.pclib.db.annotations.query.Query;
import lu.kbra.pclib.db.base.DeferredDatabase;
import lu.kbra.pclib.db.domain.table.DefaultQueryHints;
import lu.kbra.pclib.db.domain.table.meta.DefaultQueryableHints;
import lu.kbra.pclib.db.factory.QueryableConstructors;
import lu.kbra.pclib.db.query.ParamFunction;
import lu.kbra.pclib.db.registrar.SQLQueryableRegistrar;
import lu.kbra.pclib.db.table.DeferredDatabaseTable;
import lu.kbra.pclib.db.view.AbstractDBView;
import lu.kbra.pclib.db.view.DeferredDatabaseView;

public final class SQLQueryableSubclassGenerator {

	public ClassName generate(
			final GenerationContext generationContext,
			final Class<?> repositoryClass,
			final String beanName,
			@Nullable final Object object) {
		final boolean isTemplate = object != null && (Boolean) object;
		final String templateName = beanName + "Template";
		final boolean isInterface = repositoryClass.isInterface();

		if (!isInterface && !Modifier.isAbstract(repositoryClass.getModifiers())) {
			throw new IllegalArgumentException("Expected an abstract repository class or interface: " + repositoryClass.getName());
		}

		final boolean isView = isInterface && AbstractDBView.class.isAssignableFrom(repositoryClass);
		final Class<?> entryType = isInterface ? SQLQueryableRegistrar.getEntryType(repositoryClass) : null;

		final Class<?> superclass = isInterface ? isView ? DeferredDatabaseView.class : DeferredDatabaseTable.class : repositoryClass;

		final List<QueryMethod> queryMethods = this.findQueryMethods(repositoryClass, isInterface);

		final GeneratedClass generatedClass = generationContext.getGeneratedClasses()
				.addForFeatureComponent("sql-queryable" + (isTemplate ? "-" + beanName : ""), repositoryClass, builder -> {

					builder.addModifiers(PUBLIC);

					if (isInterface) {
						builder.superclass(ParameterizedTypeName.get(ClassName.get(superclass), TypeName.get(entryType)));
						builder.addSuperinterface(TypeName.get(repositoryClass));
						this.addInterfaceConstructor(builder, repositoryClass, superclass, isTemplate, templateName);
						this.addConstructorMethodStubs(builder, repositoryClass);
					} else {
						builder.superclass(TypeName.get(repositoryClass));
						this.addConstructors(builder, repositoryClass, isTemplate, templateName);
					}

					final MethodSpec.Builder initMethod = MethodSpec.methodBuilder("initQueries_").addModifiers(PRIVATE);

					initMethod.addStatement(
							"final $T<$T<$T, $T>> list = ($T<$T<$T, $T>>) super.customHints.computeIfAbsent($T.TO_RESOLVE_QUERIES, k -> new $T<>())",
							List.class,
							Map.class,
							String.class,
							Object.class,
							List.class,
							Map.class,
							String.class,
							Object.class,
							DefaultQueryHints.class,
							ArrayList.class);

					for (final QueryMethod queryMethod : queryMethods) {
						initMethod.beginControlFlow("list.add(new $T<String, Object>()", HashMap.class)
								.beginControlFlow("")
								.addStatement("put($T.QUERY_METHOD_NAME, $S)", DefaultQueryHints.class, queryMethod.method.getName())
								.addStatement("put($T.QUERY_METHOD_CONSUMER, ($T<$T>) (n) -> $L = n)",
										DefaultQueryHints.class,
										Consumer.class,
										ParamFunction.class,
										queryMethod.fieldName)
								.endControlFlow()
								.endControlFlow(")");

						this.addQueryField(builder, queryMethod);
						this.addQueryMethod(builder, queryMethod);
					}

					builder.addMethod(initMethod.build());
				});

		return generatedClass.getName();
	}

	private List<QueryMethod> findQueryMethods(final Class<?> repositoryClass, final boolean isInterface) {
		final List<QueryMethod> queryMethods = new ArrayList<>();
		int index = 0;

		for (final Method method : PCUtils.getAllMethods(repositoryClass)) {
			if (!AnnotatedElementUtils.hasAnnotation(method, Query.class)) {
				continue;
			}

			final int modifiers = method.getModifiers();

			if (Modifier.isStatic(modifiers) || Modifier.isPrivate(modifiers)) {
				continue;
			}

			if (!isInterface && Modifier.isFinal(modifiers)) {
				throw new IllegalStateException("Cannot override final @Query method: " + method.toGenericString());
			}

			queryMethods.add(new QueryMethod(method, "query__" + method.getName() + "_" + (++index)));
		}

		return queryMethods;
	}

	private void addConstructors(
			final TypeSpec.Builder builder,
			final Class<?> repositoryClass,
			final boolean isTemplate,
			final String templateName) {
		boolean foundConstructor = false;

		for (final Constructor<?> constructor : repositoryClass.getDeclaredConstructors()) {
			final int modifiers = constructor.getModifiers();

			if (Modifier.isPrivate(modifiers)) {
				continue;
			}

			foundConstructor = true;

			final MethodSpec.Builder generatedConstructor = MethodSpec.constructorBuilder();

			this.addConstructorModifiers(generatedConstructor, modifiers);

			final Parameter[] parameters = constructor.getParameters();
			final Type[] genericTypes = constructor.getGenericParameterTypes();
			final List<String> arguments = new ArrayList<>();

			for (int i = 0; i < parameters.length; i++) {
				final Parameter parameter = parameters[i];
				final String parameterName = parameter.isNamePresent() ? parameter.getName() : "arg" + i;

				final ParameterSpec.Builder parameterBuilder = ParameterSpec.builder(TypeName.get(genericTypes[i]), parameterName);

				for (final Annotation annotation : parameter.getAnnotations()) {
					parameterBuilder.addAnnotation(AnnotationSpec.get(annotation));
				}

				generatedConstructor.addParameter(parameterBuilder.build());
				arguments.add(parameterName);
			}

			if (isTemplate) {
				generatedConstructor.addParameter(ParameterSpec.builder(QueryableTemplate.class, "template")
						.addAnnotation(AnnotationSpec.builder(Qualifier.class).addMember("value", "$S", templateName).build())
						.build());
			}

			this.addConstructorExceptions(generatedConstructor, constructor);

			generatedConstructor.addStatement("super($L)", CodeBlock.join(arguments.stream().map(CodeBlock::of).toList(), ", "));
			generatedConstructor
					.addStatement("super.customHints.put($T.TARGET_CLASS, $T.class)", DefaultQueryableHints.class, repositoryClass);

			if (isTemplate) {
				generatedConstructor.addStatement("super.customHints.putAll(template.getHints())");
			}

			generatedConstructor.addStatement("initQueries_()");

			builder.addMethod(generatedConstructor.build());
		}

		if (!foundConstructor) {
			throw new IllegalStateException("No accessible constructor for " + repositoryClass.getName());
		}
	}

	private void addInterfaceConstructor(
			final TypeSpec.Builder builder,
			final Class<?> repositoryClass,
			final Class<?> superclass,
			final boolean isTemplate,
			final String templateName) {
		final Method factoryMethod = QueryableConstructors.getConstructorMethod(repositoryClass);
		final Constructor<?> constructor;
		if (factoryMethod == null) {
			try {
				constructor = superclass.getDeclaredConstructor(DeferredDatabase.class);
			} catch (final NoSuchMethodException e) {
				throw new IllegalStateException("No default database constructor in " + superclass.getName(), e);
			}
		} else {
			constructor = QueryableConstructors.getConstructor(superclass, factoryMethod);
		}

		final Parameter[] constructorParameters = constructor.getParameters();
		final Parameter[] sourceParameters = factoryMethod == null ? constructorParameters : factoryMethod.getParameters();

		final MethodSpec.Builder generatedConstructor = MethodSpec.constructorBuilder();

		this.addConstructorModifiers(generatedConstructor, constructor.getModifiers());

		final Type[] genericTypes = constructor.getGenericParameterTypes();
		final List<String> arguments = new ArrayList<>();

		for (int i = 0; i < constructorParameters.length; i++) {
			final Parameter constructorParameter = constructorParameters[i];
			final Parameter sourceParameter = sourceParameters[i];

			final String parameterName = constructorParameter.isNamePresent() ? constructorParameter.getName() : "arg" + i;

			final ParameterSpec.Builder parameterBuilder = ParameterSpec.builder(TypeName.get(genericTypes[i]), parameterName);

			for (final Annotation annotation : sourceParameter.getAnnotations()) {
				parameterBuilder.addAnnotation(AnnotationSpec.get(annotation));
			}

			generatedConstructor.addParameter(parameterBuilder.build());
			arguments.add(parameterName);
		}

		if (isTemplate) {
			generatedConstructor.addParameter(ParameterSpec.builder(QueryableTemplate.class, "template")
					.addAnnotation(AnnotationSpec.builder(Qualifier.class).addMember("value", "$S", templateName).build())
					.build());
		}

		this.addConstructorExceptions(generatedConstructor, constructor);

		generatedConstructor.addStatement("super($L)", CodeBlock.join(arguments.stream().map(CodeBlock::of).toList(), ", "));
		generatedConstructor.addStatement("super.customHints.put($T.TARGET_CLASS, $T.class)", DefaultQueryableHints.class, repositoryClass);

		if (isTemplate) {
			generatedConstructor.addStatement("super.customHints.putAll(template.getHints())");
		}

		generatedConstructor.addStatement("initQueries_()");

		builder.addMethod(generatedConstructor.build());
	}

	private void addConstructorMethodStubs(final TypeSpec.Builder builder, final Class<?> repositoryClass) {
		for (final Method method : repositoryClass.getMethods()) {
			if (!QueryableConstructors.isConstructorMethod(method) || !Modifier.isAbstract(method.getModifiers())) {
				continue;
			}
			final MethodSpec.Builder stub = MethodSpec.methodBuilder(method.getName())
					.addModifiers(PUBLIC)
					.addAnnotation(Override.class)
					.returns(void.class);
			final Type[] types = method.getGenericParameterTypes();
			for (int i = 0; i < types.length; i++) {
				stub.addParameter(TypeName.get(types[i]), "arg" + i);
			}
			stub.addStatement("throw new $T($S)",
					UnsupportedOperationException.class,
					"Queryable constructor methods are declarations only.");
			builder.addMethod(stub.build());
		}
	}

	private void addConstructorModifiers(final MethodSpec.Builder builder, final int modifiers) {
		if (Modifier.isPublic(modifiers)) {
			builder.addModifiers(PUBLIC);
		} else if (Modifier.isProtected(modifiers)) {
			builder.addModifiers(PROTECTED);
		}
	}

	private void addConstructorExceptions(final MethodSpec.Builder builder, final Constructor<?> constructor) {
		for (final Type exceptionType : constructor.getGenericExceptionTypes()) {
			builder.addException(TypeName.get(exceptionType));
		}
	}

	private void addQueryField(final TypeSpec.Builder builder, final QueryMethod queryMethod) {
		builder.addField(FieldSpec.builder(ParamFunction.class, queryMethod.fieldName(), PRIVATE).build());
	}

	private void addQueryMethod(final TypeSpec.Builder builder, final QueryMethod queryMethod) {
		final Method original = queryMethod.method();

		final MethodSpec.Builder generatedMethod = MethodSpec.methodBuilder(original.getName())
				.addAnnotation(Override.class)
				.returns(TypeName.get(original.getGenericReturnType()));

		final int modifiers = original.getModifiers();

		if (Modifier.isPublic(modifiers)) {
			generatedMethod.addModifiers(PUBLIC);
		} else if (Modifier.isProtected(modifiers)) {
			generatedMethod.addModifiers(PROTECTED);
		}

		if (original.isVarArgs()) {
			generatedMethod.varargs();
		}

		for (final java.lang.reflect.TypeVariable<Method> variable : original.getTypeParameters()) {
			generatedMethod.addTypeVariable(TypeVariableName.get(variable));
		}

		final Parameter[] parameters = original.getParameters();
		final Type[] genericTypes = original.getGenericParameterTypes();
		final List<String> arguments = new ArrayList<>();

		for (int i = 0; i < parameters.length; i++) {
			final String parameterName = parameters[i].isNamePresent() ? parameters[i].getName() : "arg" + i;

			generatedMethod.addParameter(TypeName.get(genericTypes[i]), parameterName);

			arguments.add(parameterName);
		}

		for (final Type exceptionType : original.getGenericExceptionTypes()) {
			generatedMethod.addException(TypeName.get(exceptionType));
		}

		final CodeBlock invocation = CodeBlock.builder()
				.add("this.$L.get($L)", queryMethod.fieldName(), CodeBlock.join(arguments.stream().map(CodeBlock::of).toList(), ", "))
				.build();

		if (original.getReturnType() == void.class) {
			generatedMethod.addStatement("$L", invocation);
		} else {
			generatedMethod.addStatement("return $L", invocation);
		}

		builder.addMethod(generatedMethod.build());
	}

	private record QueryMethod(Method method, String fieldName) {
	}

}
