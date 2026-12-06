package lu.kbra.pclib.geo.d2;

import java.util.List;

import org.joml.Vector2dc;

import lu.kbra.pclib.geo.equation.ParametricLine;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Linear2dc extends Shape2dc {

	@Override
	default ParametricLine equation() {
		return new ParametricLine(2,
				Coordinates2d.lift(this.origin()),
				Coordinates2d.lift(this.direction()),
				this.minParameter(),
				this.maxParameter());
	}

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
		return this.equation().signedDistance2D(Coordinates2d.lift(point));
	}

	@Override
	default boolean contains(final Vector2dc point) {
		return this.equation().contains(Coordinates2d.lift(point), Coordinates2d.EPSILON);
	}

	default Result3<None, Vertex2d, List<Vertex2d>> intersections(final Circle2dc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex2d, List<Vertex2d>> intersections(final Ellipse2dc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Disk2dc other) {
		return other.intersections(this);
	}
}
