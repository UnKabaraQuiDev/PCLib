package lu.kbra.pclib.geo.d3;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.internal.Equations;
import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Line3fc extends Linear3fc {

	default Result3<None, Vertex3f, Line3f> intersections(final Line3fc other) {
		return this.intersections(other, GeometryTolerance.FLOAT);
	}

	default Result3<None, Vertex3f, Line3f> intersections(final Line3fc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates3f.line(this), Coordinates3f.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3f.lower(solution.first));
		}
		return Result3.third(new Line3f(Coordinates3f.lower(solution.first), Coordinates3f.lower(solution.second)));
	}

	default Result3<None, Vertex3f, Ray3f> intersections(final Ray3fc other) {
		return this.intersections(other, GeometryTolerance.FLOAT);
	}

	default Result3<None, Vertex3f, Ray3f> intersections(final Ray3fc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates3f.line(this), Coordinates3f.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3f.lower(solution.first));
		}
		return Result3.third(new Ray3f(Coordinates3f.lower(solution.first), Coordinates3f.lower(solution.second)));
	}

	default Result3<None, Vertex3f, Segment3f> intersections(final Segment3fc other) {
		return this.intersections(other, GeometryTolerance.FLOAT);
	}

	default Result3<None, Vertex3f, Segment3f> intersections(final Segment3fc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates3f.line(this), Coordinates3f.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3f.lower(solution.first));
		}
		return Result3.third(new Segment3f(Coordinates3f.lower(solution.first), Coordinates3f.lower(solution.second)));
	}

	default Result3<None, Vertex3f, Line3f> intersections(final Plane3fc other) {
		return other.intersections(this);
	}
}
