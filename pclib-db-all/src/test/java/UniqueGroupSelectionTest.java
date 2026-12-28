import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import lu.kbra.pclib.db.annotations.entry.AutoIncrement;
import lu.kbra.pclib.db.annotations.entry.Column;
import lu.kbra.pclib.db.annotations.entry.Nullable;
import lu.kbra.pclib.db.annotations.entry.PrimaryKey;
import lu.kbra.pclib.db.annotations.entry.Unique;
import lu.kbra.pclib.db.annotations.view.SelectColumn;
import lu.kbra.pclib.db.annotations.view.Table;
import lu.kbra.pclib.db.annotations.view.View;
import lu.kbra.pclib.db.base.Database;
import lu.kbra.pclib.db.base.transaction.DBTransaction;
import lu.kbra.pclib.db.connector.SQLiteDatabaseConnector;
import lu.kbra.pclib.db.domain.table.UniqueData;
import lu.kbra.pclib.db.exception.NoMatchingRowException;
import lu.kbra.pclib.db.exception.NoUniqueKeyException;
import lu.kbra.pclib.db.exception.TooManyMatchingRowsException;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.migration.MigrationSupport;
import lu.kbra.pclib.db.table.AbstractDBTable;
import lu.kbra.pclib.db.table.DatabaseTable;
import lu.kbra.pclib.db.utils.BaseProxyDatabaseEntryUtils;
import lu.kbra.pclib.db.view.AbstractDBView;
import lu.kbra.pclib.db.view.DatabaseView;

class UniqueGroupSelectionTest {

	public static class Account implements DatabaseEntry {
		@Column
		@PrimaryKey
		@AutoIncrement
		public Long id;
		@Column
		@Nullable
		@Unique(7)
		@Unique(41)
		public String email;
		@Column
		@Nullable
		@Unique(19)
		public String username;
		@Column
		@Nullable
		@Unique(31)
		@Unique(41)
		public String tenant;
		@Column
		@Nullable
		@Unique(31)
		public String alias;

		@Column
		@Nullable
		@Unique
		public String external;

		public Account() {
		}

		Account(String email, String username, String tenant, String alias) {
			this.email = email;
			this.username = username;
			this.tenant = tenant;
			this.alias = alias;
		}
	}

	public static class Accounts extends DatabaseTable<Account> {
		public Accounts(Database db) {
			super(db, "accounts");
		}
	}

	@View(
			name = "account_view",
			tables = @Table(
					typeName = Accounts.class,
					asName = "a",
					columns = {
							@SelectColumn(name = "id"),
							@SelectColumn(name = "email"),
							@SelectColumn(name = "username"),
							@SelectColumn(name = "tenant"),
							@SelectColumn(name = "alias"),
							@SelectColumn(name = "external") }
			)
	)
	public static class AccountView extends DatabaseView<Account> {
		public AccountView(Database db) {
			super(db);
		}
	}

	@TempDir
	Path temp;
	private SQLiteDatabaseConnector connector;
	private Database db;
	private Accounts table;
	private AccountView view;
	private Account alice;
	private Account bob;

	@BeforeEach
	void setup() {
		connector = new SQLiteDatabaseConnector(temp.toUri());
		db = new Database(connector, "unique_groups", new BaseProxyDatabaseEntryUtils(connector.getProtocol()));
		table = new Accounts(db);
		view = new AccountView(db);
		db.register(table, view).scanFromBeans();
		db.create();
		table.create();
		view.create();
		alice = new Account("alice@mail", "alice", "north", "alpha");
		alice.external = "external-alice";
		table.insert(alice);
		bob = table.insert(new Account("bob@mail", "bob", "south", "beta"));
	}

	@AfterEach
	void cleanup() {
		db.drop();
		connector.reset();
	}

	private Account collision() {
		return new Account("alice@mail", "bob", "missing", "missing");
	}

	private Account absent() {
		return new Account("new@mail", "new", "east", "gamma");
	}

	@Test
	void selectsAnnotationIdsIncludingCompositeAndOverlappingGroups() {
		Map<Integer, UniqueData> groups = Arrays.stream(table.getStructure().getConstraints())
				.filter(UniqueData.class::isInstance)
				.map(UniqueData.class::cast)
				.collect(Collectors.toMap(UniqueData::getGroupId, u -> u));
		assertEquals(5, groups.size());
		assertTrue(groups.containsKey(0));
		assertEquals(2, groups.get(31).getColumns().length);
		assertEquals(2, groups.get(41).getColumns().length);
		assertEquals(1, db.getDatabaseEntryUtils().getUniqueKeys(table, collision(), 7).getKey().length);
		assertEquals(2, db.getDatabaseEntryUtils().getUniqueValues(table, collision(), 7, 19, 7).length);
		assertEquals(0, db.getDatabaseEntryUtils().getUniqueValues(table, collision(), 999).length);
		assertEquals(0, db.getDatabaseEntryUtils().getUniqueValues(table, new Account(), 7).length);
		Account composite = new Account(null, null, "south", "beta");
		assertEquals(bob.id, table.loadUnique(composite, 31).id);
		assertEquals(0, table.countUniques(new Account("alice@mail", null, "wrong", null), 41));
		assertEquals(1, table.countUniques(new Account("alice@mail", null, "north", null), 41));
		assertThrows(NoUniqueKeyException.class, () -> table.loadByUnique(collision(), 999));
	}

	@Test
	void selectsDefaultAnnotationGroupZero() {
		Account key = new Account();
		key.external = "external-alice";
		assertEquals(alice.id, table.loadUnique(key, 0).id);
		Account viewKey = new Account();
		viewKey.external = "external-alice";
		assertEquals(alice.id, view.loadUnique(viewKey, 0).id);
	}

	@Test
	void tableLoadsAndCountsUseTheSameSelection() {
		AbstractDBTable<Account> api = table;
		assertEquals(2, api.countUniques(collision()));
		assertEquals(2, api.countUniques(collision(), new int[0]));
		assertEquals(1, api.countUniques(collision(), 7));
		assertEquals(1, api.countUniques(new Account("alice@mail", "alice", "north", "alpha"), 7, 19));
		assertEquals(2, api.loadByUnique(collision(), 7, 19).size());
		assertEquals(1, api.loadByUnique(collision(), 7, 7).size());
		assertEquals(alice.id, api.loadUnique(collision(), 7).id);
		assertEquals(bob.id, api.loadUniqueIfExists(collision(), 19).get().id);
		assertFalse(api.loadUniqueIfExists(absent(), 7).isPresent());
		assertThrows(NoMatchingRowException.class, () -> api.loadUnique(absent(), 7));
		assertThrows(TooManyMatchingRowsException.class, () -> api.loadUnique(collision()));
		assertThrows(TooManyMatchingRowsException.class, () -> api.loadUniqueIfExists(collision(), 7, 19));
		assertFalse(api.existsUnique(collision()));
		assertTrue(api.existsUnique(collision(), 19));
		assertTrue(api.existsUniques(collision(), 7, 19));
		assertFalse(api.existsUniques(absent(), 7));
	}

	@Test
	void viewsSupportGroupSelectionAndLegacySignatures() {
		AbstractDBView<Account> api = view;
		assertEquals(2, api.countUniques(collision()));
		assertEquals(1, api.countUniques(collision(), 19));
		assertEquals(2, api.loadByUnique(collision(), 19, 7).size());
		assertEquals(alice.id, api.loadUnique(collision(), 7).id);
		assertEquals(bob.id, api.loadUniqueIfExists(collision(), 19).get().id);
		assertFalse(api.loadUniqueIfExists(absent(), 19).isPresent());
		assertTrue(api.existsUnique(collision(), 7));
		assertFalse(api.existsUnique(collision()));
		assertTrue(api.existsUniques(collision(), 19));
		assertFalse(api.existsUniques(absent(), 19));
		assertThrows(TooManyMatchingRowsException.class, () -> api.loadUnique(collision(), 7, 19));
		List<Account> inputs = Arrays.asList(collision(), absent());
		assertEquals(1, api.filterExistsUnique(inputs, ArrayList::new, 19).size());
		assertThrows(TooManyMatchingRowsException.class, () -> api.filterExistsUnique(inputs, ArrayList::new));
	}

	@Test
	void batchAndFilterOperationsRespectGroups() {
		List<Account> inputs = Arrays.asList(collision(), absent());
		assertEquals(1, table.filterExistsUnique(inputs, ArrayList::new, 19).size());
		assertEquals(1, table.filterExistsByUnique(inputs, ArrayList::new, 7).size());
		assertThrows(TooManyMatchingRowsException.class, () -> table.filterExistsUnique(inputs, ArrayList::new, 7, 19));
		Account pk = new Account();
		pk.id = alice.id;
		assertEquals(Collections.singletonList(pk), table.filterExists(Arrays.asList(pk, absent()), ArrayList::new));
		assertEquals(Collections.singletonList(pk), view.filterExists(Arrays.asList(pk, absent()), ArrayList::new));
		assertEquals(1, table.loadAllByUnique(Collections.singletonList(collision()), ArrayList::new, 19).size());
		List<Account> toLoad = Collections.singletonList(collision());
		assertSame(toLoad, table.loadAllUnique(toLoad, 19));
		assertEquals(bob.id, toLoad.get(0).id);
		assertTrue(table.filterExists(Collections.emptyList(), ArrayList::new).isEmpty());
	}

	@Test
	void insertFallbacksPropagateTheSelectedGroups() {
		assertEquals(alice.id, table.loadUniqueIfExistsElseInsert(collision(), 7).id);
		assertEquals(bob.id, table.loadUniqueIfExistsElseInsertAndReload(collision(), 19).id);
		Account inserted = table.loadUniqueIfExistsElseInsert(absent(), 7);
		assertNotNull(inserted.id);
		assertEquals(3, table.count());
		Account second = new Account("four@mail", "four", "west", "delta");
		assertNotNull(table.loadUniqueIfExistsElseInsertAndReload(second, 19).id);
		assertEquals(4, table.count());
	}

	@Test
	void deleteOperationsOnlyRemoveSelectedMatches() {
		assertEquals(alice.id, table.deleteUnique(collision(), 7).get().id);
		assertEquals(1, table.count());
		assertEquals(bob.id, table.deleteUniques(collision(), 19).get(0).id);
		assertEquals(0, table.count());
		assertFalse(table.deleteUnique(absent(), 7).isPresent());
	}

	@Test
	void transactionProxiesUseTheirConnectionAndForwardGroups() {
		try (DBTransaction tx = db.createTransaction()) {
			AbstractDBTable<Account> api = tx.use(table);
			Account pk = new Account();
			pk.id = alice.id;
			assertEquals(Collections.singletonList(pk), api.filterExists(Collections.singletonList(pk), ArrayList::new));
			assertEquals(1, api.countUniques(collision(), 7));
			assertEquals(alice.id, api.loadUnique(collision(), 7).id);
			assertEquals(bob.id, api.loadUniqueIfExists(collision(), 19).get().id);
			assertEquals(1, api.loadByUnique(collision(), 19).size());
			assertTrue(api.existsUnique(collision(), 7));
			assertTrue(api.existsUniques(collision(), 19));
			assertEquals(1, api.filterExistsUnique(Collections.singletonList(collision()), ArrayList::new, 7).size());
			assertEquals(1, api.filterExistsByUnique(Collections.singletonList(collision()), ArrayList::new, 19).size());
			assertEquals(1, api.loadAllByUnique(Collections.singletonList(collision()), ArrayList::new, 19).size());
			assertEquals(bob.id, api.loadAllUnique(Collections.singletonList(collision()), 19).get(0).id);
			assertEquals(alice.id, api.loadUniqueIfExistsElseInsert(collision(), 7).id);
			assertEquals(bob.id, api.loadUniqueIfExistsElseInsertAndReload(collision(), 19).id);
			Account transientRow = new Account("tx@mail", "tx", "east", "transient");
			api.insert(transientRow);
			assertEquals(transientRow.id, api.loadUnique(new Account("tx@mail", null, null, null), 7).id);
			assertEquals(alice.id, api.deleteUnique(collision(), 7).get().id);
			assertEquals(bob.id, api.deleteUniques(collision(), 19).get(0).id);
			tx.rollback();
		}
		assertEquals(2, table.count());
	}

	@Test
	void snapshotSerializationRetainsGroupsAndReadsOldDefinitions() {
		UniqueData unique = Arrays.stream(table.getStructure().getConstraints())
				.filter(UniqueData.class::isInstance)
				.map(UniqueData.class::cast)
				.findFirst()
				.get();
		assertEquals(unique.getGroupId(), MigrationSupport.deserializeUnique(MigrationSupport.serializeUnique(unique)).getGroupId());
		UniqueData legacy = new UniqueData(unique.getName(), unique.getColumns());
		assertEquals(0, MigrationSupport.deserializeUnique(MigrationSupport.serializeUnique(legacy)).getGroupId());
	}
}
