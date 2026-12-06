package lu.kbra.pclib.geo.d2;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.equation.LinearIntersection;
import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Ray2dc extends Linear2dc {

	default Result3<None, Vertex2d, Ray2d> intersections(final Line2dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex2d, Ray2d> intersections(final Line2dc other, final GeometryTolerance tolerance) {
		return other.intersections(this, tolerance);
	}

	default Result4<None, Vertex2d, Segment2d, Ray2d> intersections(final Ray2dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result4<None, Vertex2d, Segment2d, Ray2d> intersections(final Ray2dc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular());
		if (solution.kind() == LinearIntersection.Kind.NONE) {
			return Result4.first(None.INSTANCE);
		}
		final Vertex2d first = Coordinates2d.lower(solution.origin());
		switch (solution.kind()) {
		case POINT:
			return Result4.second(first);
		case SEGMENT:
			return Result4.third(new Segment2d(first, Coordinates2d.lower(solution.end())));
		case RAY:
			return Result4.fourth(new Ray2d(first, Coordinates2d.lower(solution.direction())));
		default:
			throw new AssertionError(solution.kind());
		}
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Segment2dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Segment2dc other, final GeometryTolerance tolerance) {
		return IntersectionResults2d.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()),
				Kind.SEGMENT,
				Segment2d::new);
	}
}
