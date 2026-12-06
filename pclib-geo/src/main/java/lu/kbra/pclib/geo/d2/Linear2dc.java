package lu.kbra.pclib.geo.d2;

import org.joml.Vector2dc;

public interface Linear2dc extends Shape2dc {

	Vertex2dc origin();

	Vector2dc direction();

	double minParameter();

	double maxParameter();

	/** Evaluates the supporting line, including extrapolation beyond a ray or segment. */
	default Vertex2d at(final double parameter) {
		return new Vertex2d(this.origin()).fma(parameter, this.direction());
	}

	/** Signed Cartesian distance from the infinite supporting line. */
	default double cartesianValue(final Vector2dc point) {
		return Intersections2d.line(this).signedDistance2D(Intersections2d.lift(point));
	}

	@Override
	default boolean contains(final Vector2dc point) {
		return Intersections2d.line(this).contains(Intersections2d.lift(point), Intersections2d.EPSILON);
	}
}
