package lu.kbra.pclib.geo.d3;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;
import lu.kbra.pclib.geo.result.Result3;

public interface Segment3dc extends Linear3dc {

	default Vertex3dc end() {
		return this.at(1);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Line3dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Line3dc other, final GeometryTolerance tolerance) {
		return other.intersections(this, tolerance);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Ray3dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Ray3dc other, final GeometryTolerance tolerance) {
		return other.intersections(this, tolerance);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Segment3dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Segment3dc other, final GeometryTolerance tolerance) {
		return IntersectionResults3d.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()),
				Kind.SEGMENT,
				Segment3d::new);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Plane3dc other) {
		return other.intersections(this);
	}

	/** Orthogonally projects onto the plane, with a vertex for a collapsed projection. */
	default Result2<Vertex3d, Segment3d> projected(final Plane3dc plane) {
		return plane.equation()
				.project(this.equation(), GeometryTolerance.DOUBLE.angular())
				.fold(point -> Result2.first(Coordinates3d.lower(point)), line -> {
					final Vertex3d start = Coordinates3d.lower(line.at(0));
					final Vertex3d end = Coordinates3d.lower(line.at(1));
					if (start.x == end.x && start.y == end.y && start.z == end.z) {
						return Result2.first(start);
					}
					return Result2.second(new Segment3d(start, end));
				});
	}
}
