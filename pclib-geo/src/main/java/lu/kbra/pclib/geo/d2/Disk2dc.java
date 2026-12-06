package lu.kbra.pclib.geo.d2;

import java.util.List;

import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Disk2dc extends Conic2dc {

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
	default Vertex2d at(final double angle, final double radial) {
		if (!(radial >= 0 && radial <= 1)) {
			throw new IllegalArgumentException("Radial parameter must be in [0, 1]");
		}
		return new Vertex2d(this.center()).fma(radial * this.radius() * Math.cos(angle), this.axisU())
				.fma(radial * this.radius() * Math.sin(angle), this.axisV());
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Linear2dc other) {
		return IntersectionResults2d
				.linear(this.equation().clipLine(other.equation(), Coordinates2d.EPSILON), Kind.SEGMENT, Segment2d::new);
	}

	default Result3<None, Vertex2d, List<Vertex2d>> intersections(final Circle2dc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex2d, List<Vertex2d>> intersections(final Ellipse2dc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex2d, Segment2d> intersections(final Disk2dc other) {
		throw new UnsupportedOperationException("Disk–disk intersection is not implemented");
	}
}
