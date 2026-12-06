package lu.kbra.pclib.geo.d2;

import java.util.List;

import org.joml.Vector2fc;

import lu.kbra.pclib.geo.equation.ParametricLine;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Linear2fc extends Shape2fc {

	@Override
	default ParametricLine equation() {
		return new ParametricLine(2,
				Coordinates2f.lift(this.origin()),
				Coordinates2f.lift(this.direction()),
				this.minParameter(),
				this.maxParameter());
	}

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
		return this.equation().signedDistance2D(Coordinates2f.lift(point));
	}

	@Override
	default boolean contains(final Vector2fc point) {
		return this.equation().contains(Coordinates2f.lift(point), Coordinates2f.EPSILON);
	}

	default Result3<None, Vertex2f, List<Vertex2f>> intersections(final Circle2fc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex2f, List<Vertex2f>> intersections(final Ellipse2fc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex2f, Segment2f> intersections(final Disk2fc other) {
		return other.intersections(this);
	}
}
