package lu.kbra.pclib.geo.d3;

import java.util.List;

import org.joml.Vector3fc;

public interface Shape3fc {

	boolean contains(Vector3fc point);

	/** Returns isolated intersection points. Continuous or unsupported cases throw. */
	default List<Vertex3f> intersections(final Shape3fc other) {
		return Intersections3f.between(this, other);
	}
}
