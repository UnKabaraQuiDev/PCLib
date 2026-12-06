package lu.kbra.pclib.geo.d3;

import java.util.List;

import org.joml.Vector3dc;

public interface Shape3dc {

	boolean contains(Vector3dc point);

	/** Returns isolated intersection points. Continuous or unsupported cases throw. */
	default List<Vertex3d> intersections(final Shape3dc other) {
		return Intersections3d.between(this, other);
	}
}
