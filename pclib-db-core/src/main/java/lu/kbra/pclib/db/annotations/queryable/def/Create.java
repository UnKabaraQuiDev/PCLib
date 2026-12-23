package lu.kbra.pclib.db.annotations.queryable.def;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Documented;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import lu.kbra.pclib.db.annotations.entry.DbmsFilter;
import lu.kbra.pclib.db.annotations.queryable.QueryableHint;
import lu.kbra.pclib.db.domain.table.meta.DefaultQueryableHints;
import lu.kbra.pclib.db.utils.impl.DatabaseEntryUtils;

/** Additional SQL statements executed when a table is created. */
@Documented
@Retention(RUNTIME)
@Target(TYPE)
@Repeatable(Creates.class)
@QueryableHint(type = DefaultQueryableHints.CREATE, repeatable = true, grouped = true)
public @interface Create {

	/** One complete SQL statement per element, before the table DDL. */
	@QueryableHint(type = DefaultQueryableHints.CREATE_BEFORE)
	String[] value() default {};

	/** Statements executed after the table and its indices have been created. */
	@QueryableHint(type = DefaultQueryableHints.CREATE_AFTER)
	String[] after() default {};

	@DbmsFilter
	@QueryableHint(type = DefaultQueryableHints.CREATE_DBMS)
	String dbms() default DatabaseEntryUtils.DBMS_FILTER_ALL;

}
