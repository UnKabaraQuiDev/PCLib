package lu.kbra.pclib.geo.d2;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Line2dc extends Linear2dc {

	default Result3<None, Vertex2d, Line2d> intersections(final Line2dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex2d, Line2d> intersections(final Line2dc other, final GeometryTolerance tolerance) {
		return IntersectionResults2d
				.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()), Kind.LINE, Line2d::new);
	}

	default Result3<None, Vertex2d, Ray2d> intersections(final Ray2dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex2d, Ray2d> intersections(final Ray2dc other, final GeometryTolerance tolerance) {
		return IntersectionResults2d
				.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()), Kind.RAY, Ray2d::new);
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Segment2dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Segment2dc other, final GeometryTolerance tolerance) {
		return IntersectionResults2d.linear(this.equation().intersect(other.equation(), tolerance.distance(), tolerance.angular()),
				Kind.SEGMENT,
				Segment2d::new);
	}
}
