package lu.kbra.pclib.geo.d2;

import java.util.List;

import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Circle2fc extends Conic2fc {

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

	default Vertex2f at(final float angle) {
		return this.boundaryAt(angle);
	}

	default Result3<None, Vertex2f, List<Vertex2f>> intersections(final Linear2fc other) {
		return IntersectionResults2f.points(this.equation().intersect(other.equation(), Coordinates2f.EPSILON));
	}

	default Result3<None, Vertex2f, List<Vertex2f>> intersections(final Disk2fc other) {
		return IntersectionResults2f.points(this.equation().intersectDisk(other.equation(), Coordinates2f.EPSILON));
	}

	default Result4<None, Vertex2f, List<Vertex2f>, Circle2f> intersections(final Circle2fc other) {
		return IntersectionResults2f.conic(this.equation().intersect(other.equation(), Coordinates2f.EPSILON),
				() -> new Circle2f(this.center(), this.radius()));
	}

	default Result4<None, Vertex2f, List<Vertex2f>, Circle2f> intersections(final Ellipse2fc other) {
		return IntersectionResults2f.conic(this.equation().intersect(other.equation(), Coordinates2f.EPSILON),
				() -> new Circle2f(this.center(), this.radius()));
	}
}
