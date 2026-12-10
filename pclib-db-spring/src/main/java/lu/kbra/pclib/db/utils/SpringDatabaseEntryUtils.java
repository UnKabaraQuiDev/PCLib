package lu.kbra.pclib.db.utils;

import org.springframework.aot.AotDetector;

import lu.kbra.pclib.db.domain.dialect.SQLFunctionResolver;
import lu.kbra.pclib.db.domain.dialect.SQLStructureVisitor;
import lu.kbra.pclib.db.factory.QueryableFactory;
import lu.kbra.pclib.db.factory.SpringQueryableFactory;
import lu.kbra.pclib.db.impl.DeferredSQLQueryable;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.intercept.QueryMethodInterceptor;

public class SpringDatabaseEntryUtils extends BaseProxyDatabaseEntryUtils {

	private final QueryableFactory springFactory;

	public SpringDatabaseEntryUtils(
			final String protocol,
			final SQLStructureVisitor structureVisitor,
			final SQLFunctionResolver functionResolver,
			final QueryMethodInterceptor interceptor) {
		super(protocol, structureVisitor, functionResolver);
		this.springFactory = new SpringQueryableFactory(interceptor);
		this.setProxyEnabled(true);
	}

	@Override
	protected QueryableFactory createDefaultProxyFactory() {
		return this.springFactory;
	}

	@Override
	public void initializeQueryable(final SQLQueryable<?> queryable) {
		super.initializeQueryable(queryable);
		if (AotDetector.useGeneratedArtifacts() || !(queryable instanceof DeferredSQLQueryable<?>)) {
			return;
		}
		final DeferredSQLQueryable<?> deferred = (DeferredSQLQueryable<?>) queryable;
		if (!(deferred.getInterceptor() instanceof QueryMethodInterceptor)) {
			throw new IllegalStateException("DeferredSQLQueryable must use a QueryMethodInterceptor: " + deferred.getTargetClass());
		}
		((QueryMethodInterceptor) deferred.getInterceptor()).build(queryable);
	}
}
