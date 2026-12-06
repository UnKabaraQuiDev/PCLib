package lu.kbra.pclib.geo.d2;

import org.joml.Vector2fc;

public interface Linear2fc extends Shape2fc {

	Vertex2fc origin();

	Vector2fc direction();

	float minParameter();

	float maxParameter();

	/** Evaluates the supporting line, including extrapolation beyond a ray or segment. */
	default Vertex2f at(final float parameter) {
		return new Vertex2f(this.origin()).fma(parameter, this.direction());
	}

	/** Signed Cartesian distance from the infinite supporting line. */
	default double cartesianValue(final Vector2fc point) {
		return Intersections2f.line(this).signedDistance2D(Intersections2f.lift(point));
	}

	@Override
	default boolean contains(final Vector2fc point) {
		return Intersections2f.line(this).contains(Intersections2f.lift(point), Intersections2f.EPSILON);
	}
}
