package lu.kbra.pclib.db.domain.table;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import lu.kbra.pclib.db.domain.column.ColumnData;
import lu.kbra.pclib.db.impl.DatabaseEntry;
import lu.kbra.pclib.db.table.AbstractDBTable;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

@Data
@EqualsAndHashCode(doNotUseGetters = true)
@RequiredArgsConstructor
public class TableStructure implements SQLQueryableStructure {

	public enum State {
		UNSCANNED,
		OLD_STATE,
		SELF_SCANNED,
		RELATION_SCANNED,
		READY
	}

	@EqualsAndHashCode.Exclude
	private volatile State state = State.UNSCANNED;

	public TableStructure(
			final StructureName name,
			final Class<? extends AbstractDBTable<?>> targetClass,
			final Class<? extends DatabaseEntry> entryClass,
			final Map<String, Object> hints,
			final ColumnData[] columns,
			final ConstraintData[] constraints,
			final Set<SQLQueryableDependency> dependencies) {
		this(name, targetClass, entryClass, hints);
		this.columns = columns;
		this.constraints = constraints;
		this.dependencies = dependencies;
	}

	@EqualsAndHashCode.Exclude
	private transient volatile TableStructure migrationStructure;

	@Override
	public StructureName getStructureName() {
		return this.migrationStructure == null ? this.structureName : this.migrationStructure.getStructureName();
	}

	@Override
	public ColumnData[] getColumns() {
		return this.migrationStructure == null ? this.columns : this.migrationStructure.getColumns();
	}

	@Override
	public ConstraintData[] getConstraints() {
		return this.migrationStructure == null ? this.constraints : this.migrationStructure.getConstraints();
	}

	@Override
	public Set<SQLQueryableDependency> getDependencies() {
		return this.migrationStructure == null ? this.dependencies : this.migrationStructure.getDependencies();
	}

	public State getState() {
		return this.migrationStructure == null ? this.state : this.migrationStructure.getState();
	}

	// first pass
	@NonNull
	private StructureName structureName;
	private final Class<? extends AbstractDBTable<?>> targetClass;
	private final Class<? extends DatabaseEntry> entryClass;
	private final Map<String, Object> hints;
	private ColumnData[] columns;

	// second pass
	private ConstraintData[] constraints;
	private Set<SQLQueryableDependency> dependencies;

	@Override
	public Map<String, Object> toMap() {
		final Map<String, Object> map = new HashMap<>();
		map.put("state", this.getState());
		map.put("structureName", this.getStructureName());
		map.put("targetClass", this.targetClass);
		map.put("entryClass", this.entryClass);
		map.put("hints", this.hints);
		map.put("columns", this.getColumns());
		map.put("constraints", this.getConstraints());
		map.put("dependencies", this.getDependencies());

		return map;
	}

	@Override
	public String toString() {
		return this.targetClass + "<" + this.entryClass + "> (" + this.getStructureName().getName() + ")";
	}

}
