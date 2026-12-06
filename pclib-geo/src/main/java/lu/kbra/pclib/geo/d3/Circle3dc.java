package lu.kbra.pclib.geo.d3;

import java.util.List;

import lu.kbra.pclib.geo.internal.ConicEquation;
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
		return Coordinates3d.finite(Coordinates3d.conic(this).withLine(Coordinates3d.line(other), Coordinates3d.EPSILON));
	}

	default Result3<None, Vertex3d, List<Vertex3d>> intersections(final Disk3dc other) {
		return Coordinates3d.finite(Coordinates3d.conic(this).withDisk(Coordinates3d.conic(other), Coordinates3d.EPSILON));
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Circle3dc other) {
		final ConicEquation.Solution solution = Coordinates3d.conic(this).withBoundary(Coordinates3d.conic(other), Coordinates3d.EPSILON);
		if (solution.coincident) {
			return Result4.fourth(new Circle3d(this.center(), this.normal(), this.radius()));
		}
		return Coordinates3d.finite(solution.points).fold(Result4::first, Result4::second, Result4::third);
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Ellipse3dc other) {
		final ConicEquation.Solution solution = Coordinates3d.conic(this).withBoundary(Coordinates3d.conic(other), Coordinates3d.EPSILON);
		if (solution.coincident) {
			return Result4.fourth(new Circle3d(this.center(), this.normal(), this.radius()));
		}
		return Coordinates3d.finite(solution.points).fold(Result4::first, Result4::second, Result4::third);
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Plane3dc other) {
		return other.intersections(this);
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Sphere3dc other) {
		return other.intersections(this);
	}
}
