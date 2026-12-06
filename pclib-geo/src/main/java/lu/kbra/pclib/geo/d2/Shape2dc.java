package lu.kbra.pclib.geo.d2;

import java.util.List;

import org.joml.Vector2dc;

public interface Shape2dc {

	boolean contains(Vector2dc point);

	/** Returns isolated intersection points. Continuous or unsupported cases throw. */
	default List<Vertex2d> intersections(final Shape2dc other) {
		return Intersections2d.between(this, other);
	}
}
