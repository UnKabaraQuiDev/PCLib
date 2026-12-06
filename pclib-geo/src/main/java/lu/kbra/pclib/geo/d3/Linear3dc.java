package lu.kbra.pclib.geo.d3;

import java.util.List;

import org.joml.Vector3dc;

import lu.kbra.pclib.geo.equation.ParametricLine;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Linear3dc extends Shape3dc {

	@Override
	default ParametricLine equation() {
		return new ParametricLine(3, this.origin(), this.direction(), this.minParameter(), this.maxParameter());
	}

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
		return this.equation().contains(point, Coordinates3d.EPSILON);
	}

	default Result3<None, Vertex3d, List<Vertex3d>> intersections(final Circle3dc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex3d, List<Vertex3d>> intersections(final Ellipse3dc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Disk3dc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex3d, List<Vertex3d>> intersections(final Sphere3dc other) {
		return other.intersections(this);
	}
}
