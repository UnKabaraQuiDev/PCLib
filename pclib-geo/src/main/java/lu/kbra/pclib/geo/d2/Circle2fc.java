package lu.kbra.pclib.geo.d2;

import java.util.List;

import lu.kbra.pclib.geo.internal.ConicEquation;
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
		return Coordinates2f.finite(Coordinates2f.conic(this).withLine(Coordinates2f.line(other), Coordinates2f.EPSILON));
	}

	default Result3<None, Vertex2f, List<Vertex2f>> intersections(final Disk2fc other) {
		return Coordinates2f.finite(Coordinates2f.conic(this).withDisk(Coordinates2f.conic(other), Coordinates2f.EPSILON));
	}

	default Result4<None, Vertex2f, List<Vertex2f>, Circle2f> intersections(final Circle2fc other) {
		final ConicEquation.Solution solution = Coordinates2f.conic(this).withBoundary(Coordinates2f.conic(other), Coordinates2f.EPSILON);
		if (solution.coincident) {
			return Result4.fourth(new Circle2f(this.center(), this.radius()));
		}
		return Coordinates2f.finite(solution.points).fold(Result4::first, Result4::second, Result4::third);
	}

	default Result4<None, Vertex2f, List<Vertex2f>, Circle2f> intersections(final Ellipse2fc other) {
		final ConicEquation.Solution solution = Coordinates2f.conic(this).withBoundary(Coordinates2f.conic(other), Coordinates2f.EPSILON);
		if (solution.coincident) {
			return Result4.fourth(new Circle2f(this.center(), this.radius()));
		}
		return Coordinates2f.finite(solution.points).fold(Result4::first, Result4::second, Result4::third);
	}
}
