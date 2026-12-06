package lu.kbra.pclib.geo.d2;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.equation.LinearIntersection;
import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Ray2fc extends Linear2fc {

	default Result3<None, Vertex2f, Ray2f> intersections(final Line2fc other) {
		return this.intersections(other, GeometryTolerance.FLOAT);
	}

	default Result3<None, Vertex2f, Ray2f> intersections(final Line2fc other, final GeometryTolerance tolerance) {
		return other.intersections(this, tolerance);
	}

	default Result4<None, Vertex2f, Segment2f, Ray2f> intersections(final Ray2fc other) {
		return this.intersections(other, GeometryTolerance.FLOAT);
	}

	default Result4<None, Vertex2f, Segment2f, Ray2f> intersections(final Ray2fc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular());
		if (solution.kind() == LinearIntersection.Kind.NONE) {
			return Result4.first(None.INSTANCE);
		}
		final Vertex2f first = Coordinates2f.lower(solution.origin());
		switch (solution.kind()) {
		case POINT:
			return Result4.second(first);
		case SEGMENT:
			return Result4.third(new Segment2f(first, Coordinates2f.lower(solution.end())));
		case RAY:
			return Result4.fourth(new Ray2f(first, Coordinates2f.lower(solution.direction())));
		default:
			throw new AssertionError(solution.kind());
		}
	}

	default Result3<None, Vertex2f, Segment2f> intersections(final Segment2fc other) {
		return this.intersections(other, GeometryTolerance.FLOAT);
	}

	default Result3<None, Vertex2f, Segment2f> intersections(final Segment2fc other, final GeometryTolerance tolerance) {
		return IntersectionResults2f.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()),
				Kind.SEGMENT,
				Segment2f::new);
	}
}
