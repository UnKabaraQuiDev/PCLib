package lu.kbra.pclib.geo.d3;

import org.joml.Vector3fc;

public interface Linear3fc extends Shape3fc {

	Vertex3fc origin();

	Vector3fc direction();

	float minParameter();

	float maxParameter();

	/** Evaluates the supporting line, including extrapolation beyond a ray or segment. */
	default Vertex3f at(final float parameter) {
		return new Vertex3f(this.origin()).fma(parameter, this.direction());
	}

	@Override
	default boolean contains(final Vector3fc point) {
		return Intersections3f.line(this).contains(Intersections3f.lift(point), Intersections3f.EPSILON);
	}
}
