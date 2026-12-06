package lu.kbra.pclib.geo.d2;

import java.util.List;

import lu.kbra.pclib.geo.internal.ConicEquation;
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
		return Coordinates2d.finite(Coordinates2d.conic(this).withLine(Coordinates2d.line(other), Coordinates2d.EPSILON));
	}

	default Result3<None, Vertex2d, List<Vertex2d>> intersections(final Disk2dc other) {
		return Coordinates2d.finite(Coordinates2d.conic(this).withDisk(Coordinates2d.conic(other), Coordinates2d.EPSILON));
	}

	default Result4<None, Vertex2d, List<Vertex2d>, Circle2d> intersections(final Circle2dc other) {
		final ConicEquation.Solution solution = Coordinates2d.conic(this).withBoundary(Coordinates2d.conic(other), Coordinates2d.EPSILON);
		if (solution.coincident) {
			return Result4.fourth(new Circle2d(this.center(), this.radius()));
		}
		return Coordinates2d.finite(solution.points).fold(Result4::first, Result4::second, Result4::third);
	}

	default Result4<None, Vertex2d, List<Vertex2d>, Circle2d> intersections(final Ellipse2dc other) {
		final ConicEquation.Solution solution = Coordinates2d.conic(this).withBoundary(Coordinates2d.conic(other), Coordinates2d.EPSILON);
		if (solution.coincident) {
			return Result4.fourth(new Circle2d(this.center(), this.radius()));
		}
		return Coordinates2d.finite(solution.points).fold(Result4::first, Result4::second, Result4::third);
	}
}
