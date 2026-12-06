package lu.kbra.pclib.geo.d2;

import java.util.List;

import org.joml.Vector2fc;

public interface Shape2fc {

	boolean contains(Vector2fc point);

	/** Returns isolated intersection points. Continuous or unsupported cases throw. */
	default List<Vertex2f> intersections(final Shape2fc other) {
		return Intersections2f.between(this, other);
	}
}
