package lu.kbra.pclib.geo.d3;

import java.util.List;

import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Circle3dc extends Conic3dc {

	double radius();

	@Override
	default double radiusU() {
		return this.radius();
	}

	@Override
	default double radiusV() {
		return this.radius();
	}

	@Override
	default boolean filled() {
		return false;
	}

	default Vertex3d at(final double angle) {
		return this.boundaryAt(angle);
	}

	default Result3<None, Vertex3d, List<Vertex3d>> intersections(final Linear3dc other) {
		return IntersectionResults3d.points(this.equation().intersect(other.equation(), Coordinates3d.EPSILON));
	}

	default Result3<None, Vertex3d, List<Vertex3d>> intersections(final Disk3dc other) {
		return IntersectionResults3d.points(this.equation().intersectDisk(other.equation(), Coordinates3d.EPSILON));
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Circle3dc other) {
		return IntersectionResults3d.conic(this.equation().intersect(other.equation(), Coordinates3d.EPSILON),
				() -> new Circle3d(this.center(), this.normal(), this.radius()));
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Ellipse3dc other) {
		return IntersectionResults3d.conic(this.equation().intersect(other.equation(), Coordinates3d.EPSILON),
				() -> new Circle3d(this.center(), this.normal(), this.radius()));
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Plane3dc other) {
		return other.intersections(this);
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Sphere3dc other) {
		return other.intersections(this);
	}
}
