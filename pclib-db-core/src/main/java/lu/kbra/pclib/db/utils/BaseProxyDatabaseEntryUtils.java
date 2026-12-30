package lu.kbra.pclib.db.utils;

import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.ServiceLoader;

import lu.kbra.pclib.db.dbms.registry.ColumnTypeRegistry;
import lu.kbra.pclib.db.dbms.registry.EncodingTypeRegistry;
import lu.kbra.pclib.db.domain.dialect.SQLFunctionResolver;
import lu.kbra.pclib.db.domain.dialect.SQLStructureVisitor;
import lu.kbra.pclib.db.factory.QueryableFactory;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.intercept.QueryMethodProxy;
import lu.kbra.pclib.db.query.DefaultQueryFunctionProvider;
import lu.kbra.pclib.db.query.returns.ReturnTypeMapper;
import lu.kbra.pclib.db.utils.impl.ColumnTypeProvider;
import lu.kbra.pclib.db.utils.impl.EntryInstanceProvider;
import lu.kbra.pclib.db.utils.impl.ProxyDatabaseEntryUtils;
import lu.kbra.pclib.db.utils.impl.QueryFunctionProvider;
import lu.kbra.pclib.db.utils.impl.QueryableFactoryProvider;
import lu.kbra.pclib.db.utils.registry.DefaultQueryableFactoryProvider;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BaseProxyDatabaseEntryUtils extends BaseDatabaseEntryUtils implements ProxyDatabaseEntryUtils {

	protected QueryFunctionProvider queryFunctionProvider;

	protected QueryableFactoryProvider queryableFactoryProvider = new DefaultQueryableFactoryProvider();

	@Setter(AccessLevel.NONE)
	private volatile boolean proxyEnabled;

	@Override
	public boolean isProxyEnabled() {
		return this.proxyEnabled;
	}

	@Override
	public synchronized void setProxyEnabled(final boolean enabled) {
		if (enabled && this.queryableFactoryProvider.getQueryableFactories().isEmpty()) {
			this.queryableFactoryProvider.getQueryableFactories().add(this.createDefaultProxyFactory());
		}
		this.proxyEnabled = enabled;
	}

	protected QueryableFactory createDefaultProxyFactory() {
		try {
			final ClassLoader loader = BaseProxyDatabaseEntryUtils.class.getClassLoader();
			Class.forName("net.bytebuddy.ByteBuddy", false, loader);
			return Class.forName("lu.kbra.pclib.db.factory.ByteBuddyQueryableFactory", true, loader)
					.asSubclass(QueryableFactory.class)
					.getDeclaredConstructor()
					.newInstance();
		} catch (final ReflectiveOperationException | LinkageError e) {
			throw new IllegalStateException("Runtime queryable proxies require the optional dependency net.bytebuddy:byte-buddy.", e);
		}
	}

	@Override
	public QueryableFactory getQueryableFactory(final Class<? extends SQLQueryable<?>> type) {
		if (this.proxyEnabled) {
			if (Modifier.isAbstract(type.getModifiers())) {
				return this.queryableFactoryProvider.getFactoryFor(type);
			}
			return this.queryableFactoryProvider.computeFactory(type)
					.findFirst()
					.orElseGet(() -> ProxyDatabaseEntryUtils.super.getQueryableFactory(type));
		}
		return ProxyDatabaseEntryUtils.super.getQueryableFactory(type);
	}

	@Override
	public void initializeQueryable(final SQLQueryable<?> queryable) {
		if (queryable instanceof QueryMethodProxy) {
			((QueryMethodProxy) queryable).getQueryMethodDispatcher().build(queryable);
		}
	}

	public BaseProxyDatabaseEntryUtils(final String protocol) {
		super(protocol);
		this.queryFunctionProvider = new DefaultQueryFunctionProvider(this);
		this.loadClasspathReturnTypeMappers();
	}

	public BaseProxyDatabaseEntryUtils(
			final ColumnTypeRegistry columnTypeRegistry,
			final EncodingTypeRegistry encodingTypeRegistry,
			final String protocolName) {
		super(columnTypeRegistry, encodingTypeRegistry, protocolName);
		this.queryFunctionProvider = new DefaultQueryFunctionProvider(this);
		this.loadClasspathReturnTypeMappers();
	}

	public BaseProxyDatabaseEntryUtils(
			final String protocol,
			final SQLStructureVisitor structureVisitor,
			final SQLFunctionResolver functionResolver) {
		super(protocol, structureVisitor, functionResolver);
		this.queryFunctionProvider = new DefaultQueryFunctionProvider(this);
		this.loadClasspathReturnTypeMappers();
	}

	public BaseProxyDatabaseEntryUtils(
			final ColumnTypeRegistry columnTypeRegistry,
			final EncodingTypeRegistry encodingTypeRegistry,
			final String protocol,
			final SQLStructureVisitor structureVisitor,
			final SQLFunctionResolver functionResolver) {
		super(columnTypeRegistry, encodingTypeRegistry, protocol, structureVisitor, functionResolver);
		this.queryFunctionProvider = new DefaultQueryFunctionProvider(this);
		this.loadClasspathReturnTypeMappers();
	}

	public BaseProxyDatabaseEntryUtils(
			final String dbmsQualifierName,
			final HintScanner hintScanner,
			final ColumnTypeProvider columnTypeProvider,
			final EntryInstanceProvider entryInstanceProvider,
			final SQLFunctionResolver functionResolver,
			final SQLStructureVisitor structureVisitor,
			final SQLQueryableHookManager queryableHookManager,
			final DatabaseScanner databaseScanner,
			final Map<String, Object> options) {
		super(dbmsQualifierName,
				hintScanner,
				columnTypeProvider,
				entryInstanceProvider,
				functionResolver,
				structureVisitor,
				queryableHookManager,
				databaseScanner,
				options);
		this.queryFunctionProvider = new DefaultQueryFunctionProvider(this);
		this.loadClasspathReturnTypeMappers();
	}

	public BaseProxyDatabaseEntryUtils(
			final String dbmsQualifierName,
			final HintScanner hintScanner,
			final ColumnTypeProvider columnTypeProvider,
			final EntryInstanceProvider entryInstanceProvider,
			final SQLFunctionResolver functionResolver,
			final SQLStructureVisitor structureVisitor,
			final SQLQueryableHookManager queryableHookManager,
			final DatabaseScanner databaseScanner,
			final Map<String, Object> options,
			final QueryFunctionProvider queryFunctionProvider) {
		super(dbmsQualifierName,
				hintScanner,
				columnTypeProvider,
				entryInstanceProvider,
				functionResolver,
				structureVisitor,
				queryableHookManager,
				databaseScanner,
				options);
		this.queryFunctionProvider = queryFunctionProvider;
	}

	protected void loadClasspathReturnTypeMappers() {
		final DefaultQueryFunctionProvider f = (DefaultQueryFunctionProvider) this.queryFunctionProvider;
		ServiceLoader.load(ReturnTypeMapper.class).forEach(t -> {
			if (!t.shouldRegister()) {
				return;
			}

			f.registerReturnTypeMapper(t);
		});
	}

}
