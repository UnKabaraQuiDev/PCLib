package lu.kbra.pclib.geo.d2;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.internal.Equations;
import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Line2fc extends Linear2fc {

	default Result3<None, Vertex2f, Line2f> intersections(final Line2fc other) {
		return this.intersections(other, GeometryTolerance.FLOAT);
	}

	default Result3<None, Vertex2f, Line2f> intersections(final Line2fc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates2f.line(this), Coordinates2f.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates2f.lower(solution.first));
		}
		return Result3.third(new Line2f(Coordinates2f.lower(solution.first), Coordinates2f.lower(solution.second)));
	}

	default Result3<None, Vertex2f, Ray2f> intersections(final Ray2fc other) {
		return this.intersections(other, GeometryTolerance.FLOAT);
	}

	default Result3<None, Vertex2f, Ray2f> intersections(final Ray2fc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates2f.line(this), Coordinates2f.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates2f.lower(solution.first));
		}
		return Result3.third(new Ray2f(Coordinates2f.lower(solution.first), Coordinates2f.lower(solution.second)));
	}

	default Result3<None, Vertex2f, Segment2f> intersections(final Segment2fc other) {
		return this.intersections(other, GeometryTolerance.FLOAT);
	}

	default Result3<None, Vertex2f, Segment2f> intersections(final Segment2fc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates2f.line(this), Coordinates2f.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates2f.lower(solution.first));
		}
		return Result3.third(new Segment2f(Coordinates2f.lower(solution.first), Coordinates2f.lower(solution.second)));
	}
}
