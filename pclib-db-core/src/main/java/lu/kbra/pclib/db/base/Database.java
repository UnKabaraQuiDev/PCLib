package lu.kbra.pclib.db.base;

import java.lang.reflect.Constructor;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import lu.kbra.pclib.PCUtils;
import lu.kbra.pclib.db.base.transaction.DBTransaction;
import lu.kbra.pclib.db.base.transaction.DBTransaction.TransactionCustomizer;
import lu.kbra.pclib.db.connector.DelegatingConnection;
import lu.kbra.pclib.db.connector.impl.AbstractConnection;
import lu.kbra.pclib.db.connector.impl.DatabaseConnector;
import lu.kbra.pclib.db.connector.impl.ImplicitCreationCapable;
import lu.kbra.pclib.db.connector.impl.ImplicitDeletionCapable;
import lu.kbra.pclib.db.domain.db.meta.DefaultDatabaseHints;
import lu.kbra.pclib.db.domain.dialect.SQLStructureVisitors;
import lu.kbra.pclib.db.domain.table.DatabaseStructure;
import lu.kbra.pclib.db.exception.CloseFailedException;
import lu.kbra.pclib.db.exception.CommitFailedException;
import lu.kbra.pclib.db.exception.ConnectionAlreadyClosedException;
import lu.kbra.pclib.db.exception.DBException;
import lu.kbra.pclib.db.exception.InternalDBException;
import lu.kbra.pclib.db.exception.NoStructureException;
import lu.kbra.pclib.db.exception.RollbackFailedException;
import lu.kbra.pclib.db.exception.UnsupportedQueryableTypeException;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.impl.HintsOwner;
import lu.kbra.pclib.db.impl.SQLQueryable;
import lu.kbra.pclib.db.migration.DatabaseMigration;
import lu.kbra.pclib.db.migration.MigrationOption;
import lu.kbra.pclib.db.migration.MigrationSupport;
import lu.kbra.pclib.db.table.AbstractDBTable;
import lu.kbra.pclib.db.table.DatabaseTable;
import lu.kbra.pclib.db.transaction.TransactionOption;
import lu.kbra.pclib.db.utils.BaseDatabaseEntryUtils;
import lu.kbra.pclib.db.utils.DatabaseScanner;
import lu.kbra.pclib.db.utils.impl.DatabaseEntryUtils;
import lu.kbra.pclib.db.view.AbstractDBView;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@EqualsAndHashCode
public class Database {

	@ToString
	public class TableTransaction implements DBTransaction {

		protected final ReentrantLock lock = new ReentrantLock(true);

		protected volatile boolean closed = false;
		protected volatile boolean completed = false;

		protected final Connection backingConnection;
		protected final DelegatingConnection connection;
		protected final Supplier<AbstractConnection> useMethod;
		protected final Set<TransactionOption> options = new HashSet<>();

		protected TableTransaction(final Connection backingConnection, final Consumer<TransactionCustomizer> customizer) {
			this.backingConnection = backingConnection;
			this.connection = new DelegatingConnection(backingConnection, c -> this.lock.unlock());
			this.useMethod = () -> {
				this.lock.lock();
				return this.connection;
			};

			customizer.accept(new TransactionCustomizer() {

				@Override
				public TransactionCustomizer setEnabled(final TransactionOption option, final boolean v) {
					if (v) {
						TableTransaction.this.options.add(option);
					} else {
						TableTransaction.this.options.remove(option);
					}
					return this;
				}

			});

			final StringBuilder sb = new StringBuilder();
			try {
				this.backingConnection.setAutoCommit(false);
				try (Statement stmt = backingConnection.createStatement()) {
					for (final String line : Database.this.databaseEntryUtils.getStructureVisitor().buildTransactionOptions(this.options)) {
						sb.append(line).append("\n");
						backingConnection.createStatement().execute(line);
					}
				}
			} catch (final SQLException e) {
				throw new InternalDBException("Couldn't configure connection for transaction.",
						sb.toString(),
						Database.this.getStructure(),
						e);
			}
		}

		@Override
		public void close() throws DBException {
			this.lock.lock();
			try {
				if (this.closed) {
					return;
				}

				try {
					if (!this.completed) {
						this.connection.rollback();
						this.completed = true;
					}
				} catch (final SQLException e) {
					throw new RollbackFailedException("Couldn't rollback transaction during close.", "", Database.this.getStructure(), e);
				}
			} finally {
				try {
					this.backingConnection.close();
				} catch (final SQLException e) {
					throw new CloseFailedException("Failed to close connection.", e);
				} finally {
					this.closed = true;
					this.lock.unlock();
				}
			}
		}

		@Override
		public void commit() throws DBException {
			this.executeLocked(() -> {
				try {
					this.connection.commit();
					this.completed = true;
				} catch (final SQLException e) {
					throw new CommitFailedException("Couldn't commit transaction.", "", Database.this.getStructure(), e);
				}
			});
		}

		@Override
		public AbstractConnection getConnection() {
			return this.connection;
		}

		@Override
		public boolean isClosed() {
			return this.closed;
		}

		@Override
		public void rollback() throws DBException {
			this.executeLocked(() -> {
				try {
					this.connection.rollback();
					this.completed = true;
				} catch (final SQLException e) {
					throw new RollbackFailedException("Couldn't rollback transaction.", "", Database.this.getStructure(), e);
				}
			});
		}

		@Override
		public <T extends DatabaseEntry, V extends DatabaseTable<T>> AbstractDBTable<T> use(final V inst) {
			Objects.requireNonNull(inst, "Table instance cannot be null.");
			if (!Database.this.equals(inst.getDatabase())) {
				throw new IllegalArgumentException("The table should be in the same database as the transaction.");
			}
			return inst.createProxy(this.useMethod);
		}

		protected void ensureOpen() {
			if (this.closed) {
				throw new ConnectionAlreadyClosedException("Transaction already closed.");
			}
		}

		protected void executeLocked(final Runnable action) throws DBException {
			this.lock.lock();
			try {
				this.ensureOpen();
				action.run();
			} finally {
				this.lock.unlock();
			}
		}

		protected <B> B executeLocked(final Supplier<B> action) throws DBException {
			this.lock.lock();
			try {
				this.ensureOpen();
				return action.get();
			} finally {
				this.lock.unlock();
			}
		}

	}

	protected DatabaseConnector connector;
	protected DatabaseEntryUtils databaseEntryUtils;
	protected DatabaseStructure structure;
	protected final List<AbstractDBTable<? extends DatabaseEntry>> tables = new ArrayList<>();
	protected final List<AbstractDBView<? extends DatabaseEntry>> views = new ArrayList<>();
	protected Map<String, Object> customHints = new HashMap<>();

	@Getter
	protected MigrationSupport migrationSupport;

	public <T extends SQLQueryable<?>> T createQueryable(final Class<T> type, final Object... arguments) {
		return this.databaseEntryUtils.createQueryable(type, arguments);
	}

	public <T extends SQLQueryable<?>> T createQueryable(final Class<T> type, final Constructor<?> constructor,
			final Object... arguments) {
		return this.databaseEntryUtils.createQueryable(type, constructor, arguments);
	}

	public Database(final DatabaseConnector connector, final String name) {
		this(connector, name, new BaseDatabaseEntryUtils(connector.getProtocol()));
	}

	public Database(final DatabaseConnector connector, final String name, final DatabaseEntryUtils dbEntryUtils) {
		this(connector, name, null, dbEntryUtils);
	}

	public Database(
			final DatabaseConnector connector,
			final String name,
			final Map<String, Object> customHints,
			final DatabaseEntryUtils dbEntryUtils) {
		this.connector = connector;
		if (connector instanceof ImplicitCreationCapable) {
			connector.setDatabase(name);
		}

		this.databaseEntryUtils = dbEntryUtils;
		this.customHints.put(DefaultDatabaseHints.NAME_OVERRIDE, name);
		if (this.getClass() != Database.class) {
			this.customHints.put(DefaultDatabaseHints.TARGET_CLASS, this.getClass());
		}
		if (customHints != null) {
			this.customHints.putAll(customHints);
		}
	}

	public Database setMigrationSupport(final boolean value) {
		this.customHints.put(DefaultDatabaseHints.MIGRATION_ENABLED, value);
		if (!value) {
			this.migrationSupport = null;
		}
		return this;
	}

	public Database initMigrationSupport() {
		return this.initMigrationSupport(false);
	}

	public Database initMigrationSupport(final boolean force) {
		if (this.customHints.containsKey(DefaultDatabaseHints.MIGRATION_ENABLED)
				&& !HintsOwner.getBooleanHint(this.customHints, DefaultDatabaseHints.MIGRATION_ENABLED) && !force) {
			return this;
		}
		this.customHints.putIfAbsent(DefaultDatabaseHints.MIGRATION_NAME, "__db_schema");

		if (this.migrationSupport == null) {
			this.migrationSupport = new MigrationSupport(this, Objects.toString(this.customHints.get(DefaultDatabaseHints.MIGRATION_NAME)));
		}

		this.register(this.migrationSupport.getTables());

		return this;
	}

	public OptionalInt migrate(
			final List<DatabaseMigration> migrations,
			final BiConsumer</* Database | SQLQueryable<?> */Object, /* true = created, false = existed */Boolean> successConsumer,
			final EnumSet<MigrationOption> allowedOptions) {
		return this.migrationSupport.migrate(migrations, successConsumer, allowedOptions);
	}

	public Database clearBeans() {
		this.tables.clear();
		this.views.clear();
		if (this.structure != null) {
			this.structure.getTableStructures().clear();
			this.structure.getViewStructures().clear();
		}
		this.databaseEntryUtils.setDatabaseScanner(new DatabaseScanner(this.getDatabase()));
		return this;
	}

	public Database registerTable(final AbstractDBTable<?>... table) {
		Collections.addAll(this.tables, table);
		return this;
	}

	public Database registerView(final AbstractDBView<?>... view) {
		Collections.addAll(this.views, view);
		return this;
	}

	public Database register(final SQLQueryable<?>... instances) {
		for (final SQLQueryable<?> instance : instances) {
			if (instance instanceof AbstractDBTable<?>) {
				this.registerTable((AbstractDBTable<?>) instance);
			} else if (instance instanceof AbstractDBView<?>) {
				this.registerView((AbstractDBView<?>) instance);
			} else {
				throw new UnsupportedQueryableTypeException("Unknown SQLQueryable type: " + instance);
			}
		}
		return this;
	}

	public Database scanFromBeans() {
		final DatabaseScanner scanner;
		if (this.databaseEntryUtils.getDatabaseScanner() == null) {
			scanner = new DatabaseScanner(this.getDatabase(), this.customHints);
			this.databaseEntryUtils.setDatabaseScanner(scanner);
		} else {
			scanner = this.databaseEntryUtils.getDatabaseScanner();
		}
		this.tables.forEach(t -> scanner.register(t, t.getCustomHints(), null));
		this.views.forEach(t -> scanner.register(t, t.getCustomHints(), null));
		scanner.doScan();
		this.connector.setDatabaseStructure(this.getStructure());
		return this;
	}

	public void setDatabaseStructure(final DatabaseStructure databaseStructure) {
		PCUtils.requireNull(this.structure, "DatabaseStructure was already set once.");
		Objects.requireNonNull(databaseStructure, "DatabaseStructure is null.");
		this.structure = databaseStructure;
	}

	/**
	 * Do <b>not</b> use this if you're using Migrations, call {@link #migrate(List, BiConsumer)}
	 * instead.
	 */
	public void createBeans(
			final BiConsumer</* Database | SQLQueryable<?> */Object, /* true = created, false = existed */Boolean> successConsumer)
			throws DBException {
		final BiConsumer<Object, Boolean> newSuccessConsumer;
		if (successConsumer == null) {
			newSuccessConsumer = (v, b) -> {
			};
		} else {
			newSuccessConsumer = successConsumer;
		}

		newSuccessConsumer.accept(this, this.create());

		this.structure.getDependencyTree()
				.toList()
				.stream()
				.filter(t -> t instanceof SQLQueryable<?> && !((SQLQueryable<?>) t).getStructure().isSynthetic()
						&& !((SQLQueryable<?>) t).getStructure().isInternal())
				.forEach(t -> newSuccessConsumer.accept(t, t.create()));

	}

	public boolean create() throws DBException {
		this.validateStructure();

		if (this.connector instanceof ImplicitCreationCapable) {
			return ((ImplicitCreationCapable) this.connector).create();
		} else if (this.exists()) {
			this.updateDatabaseConnector();
			return false;
		} else {
			String querySQL = null;

			try (final AbstractConnection con = this.use(); final Statement stmt = con.createStatement()) {
				querySQL = SQLStructureVisitors.forConnector(this.connector).create(this.structure);

				stmt.executeUpdate(querySQL);

				this.updateDatabaseConnector();
				return true;
			} catch (final SQLException e) {
				throw new InternalDBException("Error executing statements.", querySQL, this.getStructure(), e);
			}
		}
	}

	public DBTransaction createTransaction() {
		return new TableTransaction(this.connector.createConnection(), customizer -> {
		});
	}

	public DBTransaction createTransaction(final Consumer<TransactionCustomizer> customizer) {
		return new TableTransaction(this.connector.createConnection(), customizer);
	}

	public Database drop() throws DBException {
		this.validateStructure();

		this.connector.preDelete();
		if (this.connector instanceof ImplicitDeletionCapable) {
			this.connector.reset();
			((ImplicitDeletionCapable) this.connector).delete();
			return this.getDatabase();
		} else {
			String querySQL = null;

			try (final AbstractConnection con = this.use(); final Statement stmt = con.createStatement()) {
				querySQL = SQLStructureVisitors.forConnector(this.connector).drop(this.structure);

				stmt.executeUpdate(querySQL);

				this.connector.reset();
				this.connector.setDatabase(null);

				return this.getDatabase();
			} catch (final SQLException e) {
				throw new InternalDBException("Error executing statement.", querySQL, this.getStructure(), e);
			}
		}
	}

	public boolean exists() throws DBException {
		this.validateStructure();

		if (this.connector instanceof ImplicitCreationCapable) {
			return ((ImplicitCreationCapable) this.connector).exists();
		} else {
			try (AbstractConnection con = this.use()) {
				final DatabaseMetaData dbMetaData = con.getMetaData();

				try (final ResultSet rs = dbMetaData.getCatalogs()) {

					while (rs.next()) {
						final String catalogName = rs.getString(1);
						if (catalogName.equals(this.getDatabaseName())) {
							rs.close();

							return true;
						}
					}

					rs.close();

					return false;
				}
			} catch (final SQLException e) {
				throw new InternalDBException("Error retrieving databases.", null, this.getStructure(), e);
			}
		}
	}

	public void setMigrationSchemaName(final String migrationSchemaName) {
		if (migrationSchemaName == null || migrationSchemaName.trim().isEmpty()) {
			throw new IllegalArgumentException("Migration schema name cannot be blank.");
		}
		this.customHints.put(DefaultDatabaseHints.MIGRATION_NAME, migrationSchemaName);
	}

	public void setMigrationSupport(final MigrationSupport migrationSupport) {
		this.migrationSupport = migrationSupport;
	}

	public void updateDatabaseConnector() throws DBException {
		this.connector.setDatabase(this.getDatabaseName());
		this.connector.reset();
	}

	public AbstractConnection use() throws DBException {
		return this.getConnector().use();
	}

	protected final Database getDatabase() {
		return this;
	}

	protected void validateStructure() {
		if (this.structure == null) {
			throw new NoStructureException(
					"Database hasn't been scanned yet, use Database#register...(...).scanFromBeans() or use an indendent DatabaseScanner.\n"
							+ this.getClass() + " using target "
							+ (this.customHints != null ? this.customHints.getOrDefault(DefaultDatabaseHints.TARGET_CLASS, "<unspecified>")
									: "<no custom hints>"),
					null,
					this.structure,
					new IllegalStateException());
		}
	}

	public String getDatabaseName() {
		return this.getStructure().getName();
	}

	@Override
	public String toString() {
		return this.structure != null ? this.structure.toString() : this.getClass().getName() + "<no structure>";
	}

}
