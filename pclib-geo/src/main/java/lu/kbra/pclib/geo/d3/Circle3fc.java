package lu.kbra.pclib.geo.d3;

import java.util.List;

import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Circle3fc extends Conic3fc {

	float radius();

	@Override
	default float radiusU() {
		return this.radius();
	}

	@Override
	default float radiusV() {
		return this.radius();
	}

	@Override
	default boolean filled() {
		return false;
	}

	default Vertex3f at(final float angle) {
		return this.boundaryAt(angle);
	}

	default Result3<None, Vertex3f, List<Vertex3f>> intersections(final Linear3fc other) {
		return IntersectionResults3f.points(this.equation().intersect(other.equation(), Coordinates3f.EPSILON));
	}

	default Result3<None, Vertex3f, List<Vertex3f>> intersections(final Disk3fc other) {
		return IntersectionResults3f.points(this.equation().intersectDisk(other.equation(), Coordinates3f.EPSILON));
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Circle3fc other) {
		return IntersectionResults3f.conic(this.equation().intersect(other.equation(), Coordinates3f.EPSILON),
				() -> new Circle3f(this.center(), this.normal(), this.radius()));
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Ellipse3fc other) {
		return IntersectionResults3f.conic(this.equation().intersect(other.equation(), Coordinates3f.EPSILON),
				() -> new Circle3f(this.center(), this.normal(), this.radius()));
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Plane3fc other) {
		return other.intersections(this);
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Sphere3fc other) {
		return other.intersections(this);
	}
}
