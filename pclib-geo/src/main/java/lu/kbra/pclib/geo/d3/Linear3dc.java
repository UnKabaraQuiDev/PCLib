package lu.kbra.pclib.geo.d3;

import java.util.Optional;

import org.joml.Vector3dc;

import lu.kbra.pclib.geo.GeometryTolerance;

public interface Linear3dc extends Shape3dc {

	Vertex3dc origin();

	Vector3dc direction();

	double minParameter();

	double maxParameter();

	/** Evaluates the supporting line, including extrapolation beyond a ray or segment. */
	default Vertex3d at(final double parameter) {
		return new Vertex3d(this.origin()).fma(parameter, this.direction());
	}

	/** Returns a vertex, segment, ray, or line according to the shape of the intersection. */
	default Optional<Shape3dc> intersection(final Linear3dc other) {
		return this.intersection(other, GeometryTolerance.DOUBLE);
	}

	default Optional<Shape3dc> intersection(final Linear3dc other, final GeometryTolerance tolerance) {
		return Intersections3d.linearIntersection(this, other, tolerance);
	}

	@Override
	default boolean contains(final Vector3dc point) {
		return Intersections3d.line(this).contains(Intersections3d.lift(point), Intersections3d.EPSILON);
	}
}
