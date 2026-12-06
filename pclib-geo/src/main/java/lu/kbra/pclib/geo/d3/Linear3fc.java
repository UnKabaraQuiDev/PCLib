package lu.kbra.pclib.geo.d3;

import java.util.Optional;

import org.joml.Vector3fc;

import lu.kbra.pclib.geo.GeometryTolerance;

public interface Linear3fc extends Shape3fc {

	Vertex3fc origin();

	Vector3fc direction();

	float minParameter();

	float maxParameter();

	/** Evaluates the supporting line, including extrapolation beyond a ray or segment. */
	default Vertex3f at(final float parameter) {
		return new Vertex3f(this.origin()).fma(parameter, this.direction());
	}

	/** Returns a vertex, segment, ray, or line according to the shape of the intersection. */
	default Optional<Shape3fc> intersection(final Linear3fc other) {
		return this.intersection(other, GeometryTolerance.FLOAT);
	}

	default Optional<Shape3fc> intersection(final Linear3fc other, final GeometryTolerance tolerance) {
		return Intersections3f.linearIntersection(this, other, tolerance);
	}

	@Override
	default boolean contains(final Vector3fc point) {
		return Intersections3f.line(this).contains(Intersections3f.lift(point), Intersections3f.EPSILON);
	}
}
