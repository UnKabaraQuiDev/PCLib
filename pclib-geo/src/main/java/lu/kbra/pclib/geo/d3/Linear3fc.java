package lu.kbra.pclib.geo.d3;

import java.util.List;

import org.joml.Vector3fc;

import lu.kbra.pclib.geo.equation.ParametricLine;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Linear3fc extends Shape3fc {

	@Override
	default ParametricLine equation() {
		return new ParametricLine(3,
				Coordinates3f.lift(this.origin()),
				Coordinates3f.lift(this.direction()),
				this.minParameter(),
				this.maxParameter());
	}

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
		return this.equation().contains(Coordinates3f.lift(point), Coordinates3f.EPSILON);
	}

	default Result3<None, Vertex3f, List<Vertex3f>> intersections(final Circle3fc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex3f, List<Vertex3f>> intersections(final Ellipse3fc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex3f, Segment3f> intersections(final Disk3fc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex3f, List<Vertex3f>> intersections(final Sphere3fc other) {
		return other.intersections(this);
	}
}
