package lu.kbra.pclib.geo.d3;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.internal.Equations;
import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Ray3dc extends Linear3dc {

	default Result3<None, Vertex3d, Ray3d> intersections(final Line3dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex3d, Ray3d> intersections(final Line3dc other, final GeometryTolerance tolerance) {
		return other.intersections(this, tolerance);
	}

	default Result4<None, Vertex3d, Segment3d, Ray3d> intersections(final Ray3dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result4<None, Vertex3d, Segment3d, Ray3d> intersections(final Ray3dc other, final GeometryTolerance tolerance) {
		final LinearIntersection solution = Equations.linear(Coordinates3d.line(this), Coordinates3d.line(other), tolerance.distance(), tolerance.angular());
		if (solution == null) {
			return Result4.first(None.INSTANCE);
		}
		final Vertex3d first = Coordinates3d.lower(solution.first);
		switch (solution.kind) {
		case POINT:
			return Result4.second(first);
		case SEGMENT:
			return Result4.third(new Segment3d(first, Coordinates3d.lower(solution.second)));
		case RAY:
			return Result4.fourth(new Ray3d(first, Coordinates3d.lower(solution.second)));
		default:
			throw new AssertionError(solution.kind);
		}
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

	default Result3<None, Vertex3d, Ray3d> intersections(final Plane3dc other) {
		return other.intersections(this);
	}
}
