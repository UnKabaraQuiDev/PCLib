package lu.kbra.pclib.geo.d3;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.internal.Equations;
import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Line3dc extends Linear3dc {

	default Result3<None, Vertex3d, Line3d> intersections(final Line3dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex3d, Line3d> intersections(final Line3dc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates3d.line(this), Coordinates3d.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3d.lower(solution.first));
		}
		return Result3.third(new Line3d(Coordinates3d.lower(solution.first), Coordinates3d.lower(solution.second)));
	}

	default Result3<None, Vertex3d, Ray3d> intersections(final Ray3dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex3d, Ray3d> intersections(final Ray3dc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates3d.line(this), Coordinates3d.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3d.lower(solution.first));
		}
		return Result3.third(new Ray3d(Coordinates3d.lower(solution.first), Coordinates3d.lower(solution.second)));
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Segment3dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Segment3dc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates3d.line(this), Coordinates3d.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3d.lower(solution.first));
		}
		return Result3.third(new Segment3d(Coordinates3d.lower(solution.first), Coordinates3d.lower(solution.second)));
	}

	default Result3<None, Vertex3d, Line3d> intersections(final Plane3dc other) {
		return other.intersections(this);
	}
}
