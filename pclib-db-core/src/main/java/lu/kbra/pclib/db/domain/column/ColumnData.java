package lu.kbra.pclib.db.domain.column;

import java.util.HashMap;
import java.util.Map;

import lu.kbra.pclib.PCUtils;
import lu.kbra.pclib.datastructure.DeepCloneable;
import lu.kbra.pclib.db.domain.column.meta.DefaultColumnHints;
import lu.kbra.pclib.db.domain.column.type.ColumnType;
import lu.kbra.pclib.db.domain.table.StructureName;
import lu.kbra.pclib.db.domain.table.StructureNameOwner;
import lu.kbra.pclib.db.impl.HintsOwner;
import lu.kbra.pclib.db.utils.impl.StorageBinding;
import lu.kbra.pclib.impl.MapConvertible;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ColumnData implements Cloneable, StructureNameOwner, HintsOwner, MapConvertible, DeepCloneable {

	protected final String localName;
	protected final String localQualifiedName;
	protected final StructureName structureName;
	protected final Map<String, Object> typeHints;
	protected final ColumnType<?, ?> type;
	protected final StorageBinding storageBinding;
	protected final Map<String, Object> hints;

	@Override
	public ColumnData clone() {
		return PCUtils.safeClone(super::clone);
	}

	@Override
	public ColumnData deepClone() {
		return new ColumnData(DeepCloneable.deepClone(this.localName),
				DeepCloneable.deepClone(this.localQualifiedName),
				DeepCloneable.deepClone(this.structureName),
				new HashMap<>(this.typeHints),
				DeepCloneable.deepClone(this.type),
				DeepCloneable.deepClone(this.storageBinding),
				new HashMap<>(this.hints));
	}

	@SuppressWarnings("unchecked")
	public <Tjava, Tjdbc> ColumnType<Tjava, Tjdbc> getType() {
		return (ColumnType<Tjava, Tjdbc>) this.type;
	}

	public String getColumnId() {
		return this.getStringHint(DefaultColumnHints.COLUMN_ID);
	}

	public boolean hasDefaultValue() {
		return this.hasHint(DefaultColumnHints.DEFAULT_VALUE);
	}

	public boolean hasOnUpdate() {
		return this.hasHint(DefaultColumnHints.ON_UPDATE);
	}

	@SuppressWarnings("unchecked")
	public <V> V getTypeHint(final String key) {
		return (V) this.typeHints.get(key);
	}

	@SuppressWarnings("unchecked")
	public <V> V getTypeHint(final String key, final V default_) {
		return (V) this.typeHints.getOrDefault(key, default_);
	}

	public <V> boolean hasTypeHint(final String key) {
		return this.typeHints.containsKey(key);
	}

	public boolean isGenerated() {
		return this.hasHint(DefaultColumnHints.GENERATED_STORAGE_TYPE);
	}

	public boolean isPrimaryKey() {
		return this.hasHint(DefaultColumnHints.PRIMARY_KEY) && this.getBooleanHint(DefaultColumnHints.PRIMARY_KEY);
	}

	public boolean isUnique() {
		return this.hasHint(DefaultColumnHints.UNIQUE);
	}

	public boolean isIndexed() {
		return this.hasHint(DefaultColumnHints.INDEX);
	}

	public boolean isForeignKey() {
		return this.hasHint(DefaultColumnHints.FOREIGN_KEY_TABLE);
	}

	public boolean isNullable() {
		return this.hasHint(DefaultColumnHints.NULLABLE) && this.getBooleanHint(DefaultColumnHints.NULLABLE);
	}

	public boolean isAutoIncrement() {
		return this.hasHint(DefaultColumnHints.AUTO_INCREMENT) && this.getBooleanHint(DefaultColumnHints.AUTO_INCREMENT);
	}

	public boolean hasInsertExpression() {
		return this.hasHint(DefaultColumnHints.INSERT_EXPR);
	}

	public boolean needsInsertExpressionValue() {
		return this.getHint(DefaultColumnHints.INSERT_EXPR_VALUE, true);
	}

	public boolean hasUpdateExpression() {
		return this.hasHint(DefaultColumnHints.UPDATE_EXPR);
	}

	public boolean needsUpdateExpressionValue() {
		return this.hasHint(DefaultColumnHints.UPDATE_EXPR_VALUE) && this.getBooleanHint(DefaultColumnHints.UPDATE_EXPR_VALUE);
	}

	public String getDefaultValue() {
		return this.getStringHint(DefaultColumnHints.DEFAULT_VALUE);
	}

	@Override
	public Map<String, Object> toMap() {
		final Map<String, Object> map = new HashMap<>();

		map.put("localName", this.localName);
		map.put("localQualifiedName", this.localQualifiedName);
		map.put("structureName", this.structureName);
		map.put("typeHints", this.typeHints);
		map.put("type", this.type);
		map.put("storageBinding", this.storageBinding);
		map.put("hints", this.hints);

		return map;
	}

}
