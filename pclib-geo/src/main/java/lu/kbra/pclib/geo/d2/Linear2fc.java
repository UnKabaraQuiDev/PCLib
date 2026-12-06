package lu.kbra.pclib.geo.d2;

import java.util.List;

import org.joml.Vector2fc;

import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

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
		return Coordinates2f.line(this).signedDistance2D(Coordinates2f.lift(point));
	}

	@Override
	default boolean contains(final Vector2fc point) {
		return Coordinates2f.line(this).contains(Coordinates2f.lift(point), Coordinates2f.EPSILON);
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
