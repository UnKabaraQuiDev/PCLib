package lu.kbra.pclib.geo.d3;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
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
}
