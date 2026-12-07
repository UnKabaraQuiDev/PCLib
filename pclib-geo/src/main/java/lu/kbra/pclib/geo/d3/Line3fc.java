package lu.kbra.pclib.geo.d3;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;
import lu.kbra.pclib.geo.result.Result3;

public interface Line3fc extends Linear3fc {

	default Result3<None, Vertex3f, Line3f> intersections(final Line3fc other) {
		return this.intersections(other, GeometryTolerance.FLOAT);
	}

	default Result3<None, Vertex3f, Line3f> intersections(final Line3fc other, final GeometryTolerance tolerance) {
		return IntersectionResults3f
				.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()), Kind.LINE, Line3f::new);
	}

	default Result3<None, Vertex3f, Ray3f> intersections(final Ray3fc other) {
		return this.intersections(other, GeometryTolerance.FLOAT);
	}

	default Result3<None, Vertex3f, Ray3f> intersections(final Ray3fc other, final GeometryTolerance tolerance) {
		return IntersectionResults3f
				.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()), Kind.RAY, Ray3f::new);
	}

	default Result3<None, Vertex3f, Segment3f> intersections(final Segment3fc other) {
		return this.intersections(other, GeometryTolerance.FLOAT);
	}

	default Result3<None, Vertex3f, Segment3f> intersections(final Segment3fc other, final GeometryTolerance tolerance) {
		return IntersectionResults3f.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()),
				Kind.SEGMENT,
				Segment3f::new);
	}

	default Result3<None, Vertex3f, Line3f> intersections(final Plane3fc other) {
		return other.intersections(this);
	}

	/** Orthogonally projects onto the plane, with a vertex for a collapsed projection. */
	default Result2<Vertex3f, Line3f> projected(final Plane3fc plane) {
		return plane.equation()
				.project(this.equation(), GeometryTolerance.FLOAT.angular())
				.fold(point -> Result2.first(Coordinates3f.lower(point)), line -> {
					final Vertex3f origin = Coordinates3f.lower(line.at(0));
					final Vertex3f direction = Coordinates3f.lower(line.direction());
					if (direction.x == 0 && direction.y == 0 && direction.z == 0) {
						return Result2.first(origin);
					}
					return Result2.second(new Line3f(origin, direction));
				});
	}
}
