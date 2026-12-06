package lu.kbra.pclib.geo.d2;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.internal.Equations;
import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Line2dc extends Linear2dc {

	default Result3<None, Vertex2d, Line2d> intersections(final Line2dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex2d, Line2d> intersections(final Line2dc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates2d.line(this), Coordinates2d.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates2d.lower(solution.first));
		}
		return Result3.third(new Line2d(Coordinates2d.lower(solution.first), Coordinates2d.lower(solution.second)));
	}

	default Result3<None, Vertex2d, Ray2d> intersections(final Ray2dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex2d, Ray2d> intersections(final Ray2dc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates2d.line(this), Coordinates2d.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates2d.lower(solution.first));
		}
		return Result3.third(new Ray2d(Coordinates2d.lower(solution.first), Coordinates2d.lower(solution.second)));
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Segment2dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Segment2dc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates2d.line(this), Coordinates2d.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates2d.lower(solution.first));
		}
		return Result3.third(new Segment2d(Coordinates2d.lower(solution.first), Coordinates2d.lower(solution.second)));
	}
}
