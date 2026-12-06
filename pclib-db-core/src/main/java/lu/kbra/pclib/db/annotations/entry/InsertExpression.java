package lu.kbra.pclib.db.annotations.entry;

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import lu.kbra.pclib.db.domain.column.meta.DefaultColumnHints;
import lu.kbra.pclib.db.utils.impl.DatabaseEntryUtils;

@Documented
@Retention(RUNTIME)
@Target({ FIELD, ANNOTATION_TYPE, METHOD })
public @interface InsertExpression {

	String FIELD_NAME = "{" + DatabaseEntryUtils.FIELD_NAME_KEY + "}";

	@DbmsFilter
	String dbms() default DatabaseEntryUtils.DBMS_FILTER_ALL;

	@ColumnHint(type = DefaultColumnHints.INSERT_EXPR)
	String value();

	/** Bind the field value using its column type. Use false for expressions without parameters. */
	@ColumnHint(type = DefaultColumnHints.INSERT_EXPR_VALUE)
	boolean current() default true;

}
