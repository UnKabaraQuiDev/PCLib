package lu.kbra.pclib.geo.d3;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.equation.LinearIntersection;
import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;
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
		final LinearIntersection solution = this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular());
		if (solution.kind() == LinearIntersection.Kind.NONE) {
			return Result4.first(None.INSTANCE);
		}
		final Vertex3d first = Coordinates3d.lower(solution.origin());
		switch (solution.kind()) {
		case POINT:
			return Result4.second(first);
		case SEGMENT:
			return Result4.third(new Segment3d(first, Coordinates3d.lower(solution.end())));
		case RAY:
			return Result4.fourth(new Ray3d(first, Coordinates3d.lower(solution.direction())));
		default:
			throw new AssertionError(solution.kind());
		}
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Segment3dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Segment3dc other, final GeometryTolerance tolerance) {
		return IntersectionResults3d.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()),
				Kind.SEGMENT,
				Segment3d::new);
	}

	default Result3<None, Vertex3d, Ray3d> intersections(final Plane3dc other) {
		return other.intersections(this);
	}

	/** Orthogonally projects onto the plane, with a vertex for a collapsed projection. */
	default Result2<Vertex3d, Ray3d> projected(final Plane3dc plane) {
		return plane.equation()
				.project(this.equation(), GeometryTolerance.DOUBLE.angular())
				.fold(point -> Result2.first(Coordinates3d.lower(point)), line -> {
					final Vertex3d origin = Coordinates3d.lower(line.at(0));
					final Vertex3d direction = Coordinates3d.lower(line.direction());
					if (direction.x == 0 && direction.y == 0 && direction.z == 0) {
						return Result2.first(origin);
					}
					return Result2.second(new Ray3d(origin, direction));
				});
	}
}
