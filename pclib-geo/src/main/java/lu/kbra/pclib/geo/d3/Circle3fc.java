package lu.kbra.pclib.geo.d3;

import java.util.List;

import lu.kbra.pclib.geo.internal.ConicEquation;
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
		return Coordinates3f.finite(Coordinates3f.conic(this).withLine(Coordinates3f.line(other), Coordinates3f.EPSILON));
	}

	default Result3<None, Vertex3f, List<Vertex3f>> intersections(final Disk3fc other) {
		return Coordinates3f.finite(Coordinates3f.conic(this).withDisk(Coordinates3f.conic(other), Coordinates3f.EPSILON));
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Circle3fc other) {
		final ConicEquation.Solution solution = Coordinates3f.conic(this).withBoundary(Coordinates3f.conic(other), Coordinates3f.EPSILON);
		if (solution.coincident) {
			return Result4.fourth(new Circle3f(this.center(), this.normal(), this.radius()));
		}
		return Coordinates3f.finite(solution.points).fold(Result4::first, Result4::second, Result4::third);
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Ellipse3fc other) {
		final ConicEquation.Solution solution = Coordinates3f.conic(this).withBoundary(Coordinates3f.conic(other), Coordinates3f.EPSILON);
		if (solution.coincident) {
			return Result4.fourth(new Circle3f(this.center(), this.normal(), this.radius()));
		}
		return Coordinates3f.finite(solution.points).fold(Result4::first, Result4::second, Result4::third);
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Plane3fc other) {
		return other.intersections(this);
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Sphere3fc other) {
		return other.intersections(this);
	}
}
