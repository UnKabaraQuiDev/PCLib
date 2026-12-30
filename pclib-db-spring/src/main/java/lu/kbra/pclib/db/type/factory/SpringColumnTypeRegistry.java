package lu.kbra.pclib.db.type.factory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.fasterxml.jackson.databind.ObjectMapper;

import lu.kbra.pclib.db.dbms.registry.ColumnTypeRegistry;
import lu.kbra.pclib.db.domain.column.meta.DefaultTypeHints;
import lu.kbra.pclib.db.type.ArrayColumnType;
import lu.kbra.pclib.db.type.ListColumnType;
import lu.kbra.pclib.db.type.MapColumnType;
import lu.kbra.pclib.db.utils.DelegatingHintOwner;
import lu.kbra.pclib.db.utils.registry.ColumnTypeFactory;

import lombok.RequiredArgsConstructor;

/**
 * Not registered as a java Service because it's a component
 */
@RequiredArgsConstructor
public class SpringColumnTypeRegistry implements DatabaseColumnTypeFactory {

	private final ObjectMapper objectMapper;

	@Override
	public void registerColumnTypes(final List<ColumnTypeFactory<?>> typeMap) {
		ColumnTypeRegistry.registerType(ListColumnType.class,
				(clazz, map, etp) -> clazz == List.class || clazz == ArrayList.class || clazz == LinkedList.class
						? ColumnTypeRegistry.TYPE_CATCH_ALL_SCORE
						: ColumnTypeRegistry.EXCLUDE,
				(type, map, etp) -> new ListColumnType(this.objectMapper,
						etp.getTypeFor(String.class, new DelegatingHintOwner(Map.of(DefaultTypeHints.JSON, true)))),
				typeMap);

		ColumnTypeRegistry.registerType(ArrayColumnType.class,
				(clazz, map, etp) -> clazz.isArray() ? ColumnTypeRegistry.TYPE_CATCH_ALL_SCORE : ColumnTypeRegistry.EXCLUDE,
				(type, map, etp) -> {
					final Class<?> arrayClass = (Class<?>) type
							.orElseThrow(() -> new UnsupportedOperationException("ArrayColumnType requires the exact Java type."))
							.getType();

					return new ArrayColumnType<>(this.objectMapper,
							etp.getTypeFor(String.class, new DelegatingHintOwner(Map.of(DefaultTypeHints.JSON, true))),
							(Class<Object[]>) arrayClass);
				},
				typeMap);

		ColumnTypeRegistry
				.registerType(MapColumnType.class,
						(clazz, map, etp) -> clazz == Map.class || clazz == HashMap.class || clazz == LinkedHashMap.class
								|| clazz == TreeMap.class ? ColumnTypeRegistry.TYPE_CATCH_ALL_SCORE : ColumnTypeRegistry.EXCLUDE,
						(type, map, etp) -> new MapColumnType(this.objectMapper,
								etp.getTypeFor(String.class, new DelegatingHintOwner(Map.of(DefaultTypeHints.JSON, true)))),
						typeMap);
	}

	@Override
	public boolean supports(final String dbmsQualifierName) {
		return true;
	}

}
