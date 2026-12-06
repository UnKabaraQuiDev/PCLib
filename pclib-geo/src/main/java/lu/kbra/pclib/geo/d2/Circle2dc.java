package lu.kbra.pclib.geo.d2;

import java.util.List;

import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Circle2dc extends Conic2dc {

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

	default Vertex2d at(final double angle) {
		return this.boundaryAt(angle);
	}

	default Result3<None, Vertex2d, List<Vertex2d>> intersections(final Linear2dc other) {
		return IntersectionResults2d.points(this.equation().intersect(other.equation(), Coordinates2d.EPSILON));
	}

	default Result3<None, Vertex2d, List<Vertex2d>> intersections(final Disk2dc other) {
		return IntersectionResults2d.points(this.equation().intersectDisk(other.equation(), Coordinates2d.EPSILON));
	}

	default Result4<None, Vertex2d, List<Vertex2d>, Circle2d> intersections(final Circle2dc other) {
		return IntersectionResults2d.conic(this.equation().intersect(other.equation(), Coordinates2d.EPSILON),
				() -> new Circle2d(this.center(), this.radius()));
	}

	default Result4<None, Vertex2d, List<Vertex2d>, Circle2d> intersections(final Ellipse2dc other) {
		return IntersectionResults2d.conic(this.equation().intersect(other.equation(), Coordinates2d.EPSILON),
				() -> new Circle2d(this.center(), this.radius()));
	}
}
