package lu.kbra.pclib.geo.d2;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Segment2dc extends Linear2dc {

	default Vertex2dc end() {
		return this.at(1);
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Line2dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Line2dc other, final GeometryTolerance tolerance) {
		return other.intersections(this, tolerance);
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Ray2dc other) {
		return this.intersections(other, GeometryTolerance.DOUBLE);
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Ray2dc other, final GeometryTolerance tolerance) {
		return other.intersections(this, tolerance);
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
