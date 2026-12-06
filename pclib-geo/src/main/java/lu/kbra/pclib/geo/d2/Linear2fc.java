package lu.kbra.pclib.geo.d2;

import java.util.Optional;

import org.joml.Vector2fc;

import lu.kbra.pclib.geo.GeometryTolerance;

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

	/** Returns a vertex, segment, ray, or line according to the shape of the intersection. */
	default Optional<Shape2fc> intersection(final Linear2fc other) {
		return this.intersection(other, GeometryTolerance.FLOAT);
	}

	default Optional<Shape2fc> intersection(final Linear2fc other, final GeometryTolerance tolerance) {
		return Intersections2f.linearIntersection(this, other, tolerance);
	}

	@Override
	default boolean contains(final Vector2fc point) {
		return Intersections2f.line(this).contains(Intersections2f.lift(point), Intersections2f.EPSILON);
	}
}
