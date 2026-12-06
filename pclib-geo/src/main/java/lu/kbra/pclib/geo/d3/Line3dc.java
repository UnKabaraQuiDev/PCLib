package lu.kbra.pclib.geo.d3;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Line3dc extends Linear3dc {

	default Result3<None, Vertex3d, Line3d> intersections(final Line3dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex3d, Line3d> intersections(final Line3dc other, final GeometryTolerance tolerance) {
		return IntersectionResults3d
				.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()), Kind.LINE, Line3d::new);
	}

	default Result3<None, Vertex3d, Ray3d> intersections(final Ray3dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex3d, Ray3d> intersections(final Ray3dc other, final GeometryTolerance tolerance) {
		return IntersectionResults3d
				.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()), Kind.RAY, Ray3d::new);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Segment3dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Segment3dc other, final GeometryTolerance tolerance) {
		return IntersectionResults3d.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()),
				Kind.SEGMENT,
				Segment3d::new);
	}

	default Result3<None, Vertex3d, Line3d> intersections(final Plane3dc other) {
		return other.intersections(this);
	}
}
