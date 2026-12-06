package lu.kbra.pclib.geo.d3;

import org.joml.Vector3dc;

public interface Linear3dc extends Shape3dc {

	Vertex3dc origin();

	Vector3dc direction();

	double minParameter();

	double maxParameter();

	/** Evaluates the supporting line, including extrapolation beyond a ray or segment. */
	default Vertex3d at(final double parameter) {
		return new Vertex3d(this.origin()).fma(parameter, this.direction());
	}

	@Override
	default boolean contains(final Vector3dc point) {
		return Intersections3d.line(this).contains(Intersections3d.lift(point), Intersections3d.EPSILON);
	}
}
