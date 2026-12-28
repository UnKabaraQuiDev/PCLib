package lu.kbra.pclib.db.domain.table;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import lu.kbra.pclib.PCUtils;
import lu.kbra.pclib.db.domain.column.ColumnData;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@AllArgsConstructor
@EqualsAndHashCode
public class UniqueData implements ConstraintData {

	private final String name;
	private final ColumnData[] columns;
	private final int groupId;

	public UniqueData(final String name, final ColumnData[] columns) {
		this(name, columns, 0);
	}

	public UniqueData(final SQLQueryableStructure table, final ColumnData[] columns) {
		final String name = "uq_" + table.getName() + "_"
				+ Arrays.stream(columns).map(ColumnData::getLocalName).collect(Collectors.joining("_"));
		if (name.length() > ConstraintData.NAME_MAX_LENGTH) {
			this.name = "uq_" + table.getName() + "_" + columns[0] + "_" + columns.length;
		} else {
			this.name = name;
		}
		this.columns = columns;
		this.groupId = 0;
	}

	@Override
	public Map<String, Object> toMap() {
		final Map<String, Object> map = new HashMap<>();

		map.put("name", this.name);
		map.put("columns", this.columns);
		map.put("groupId", this.groupId);

		return map;
	}

	@Override
	public CheckData clone() {
		return PCUtils.safeClone(super::clone);
	}

}
