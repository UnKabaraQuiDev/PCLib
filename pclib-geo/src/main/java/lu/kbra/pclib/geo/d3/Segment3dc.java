package lu.kbra.pclib.geo.d3;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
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
}
