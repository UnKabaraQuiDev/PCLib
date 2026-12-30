package shared.migration.schema.data;

import lu.kbra.pclib.db.annotations.entry.AutoIncrement;
import lu.kbra.pclib.db.annotations.entry.Column;
import lu.kbra.pclib.db.annotations.entry.ColumnId;
import lu.kbra.pclib.db.annotations.entry.Index;
import lu.kbra.pclib.db.annotations.entry.PrimaryKey;
import lu.kbra.pclib.db.annotations.entry.def.MaxLength;
import lu.kbra.pclib.db.impl.DatabaseEntry;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AxaData2 implements DatabaseEntry {

	@Column
	@PrimaryKey
	@AutoIncrement
	private Long id;

	@Column
	private Long garageId;

	@Column
	@Index(name = "idx_abc")
	@MaxLength(80)
	@ColumnId("city-name")
	private String name;

	@Column
	@Index
	@MaxLength(10)
	@ColumnId("postal-code")
	private String postalCode;

	@Column
	private String country;

}
