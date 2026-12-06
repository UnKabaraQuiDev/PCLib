package lu.kbra.pclib.geo.d3;

import java.util.List;

import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Disk3dc extends Conic3dc {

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
		return true;
	}

	/** The radial parameter ranges from zero at the center to one at the boundary. */
	default Vertex3d at(final double angle, final double radial) {
		if (!(radial >= 0 && radial <= 1)) {
			throw new IllegalArgumentException("Radial parameter must be in [0, 1]");
		}
		return new Vertex3d(this.center())
				.fma((radial * this.radius() * Math.cos(angle)), this.axisU())
				.fma((radial * this.radius() * Math.sin(angle)), this.axisV());
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Linear3dc other) {
		final LinearIntersection solution = Coordinates3d.conic(this).diskWithLine(Coordinates3d.line(other), Coordinates3d.EPSILON);
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3d.lower(solution.first));
		}
		return Result3.third(new Segment3d(Coordinates3d.lower(solution.first), Coordinates3d.lower(solution.second)));
	}

	default Result3<None, Vertex3d, List<Vertex3d>> intersections(final Circle3dc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex3d, List<Vertex3d>> intersections(final Ellipse3dc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Disk3dc other) {
		throw new UnsupportedOperationException("Disk–disk intersection is not implemented");
	}

	default Result4<None, Vertex3d, Segment3d, Disk3d> intersections(final Plane3dc other) {
		return other.intersections(this);
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Sphere3dc other) {
		return other.intersections(this);
	}
}
