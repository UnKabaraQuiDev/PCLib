package lu.kbra.pclib.geo.d3;

import java.util.List;

import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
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
		return new Vertex3d(this.center()).fma(radial * this.radius() * Math.cos(angle), this.axisU())
				.fma(radial * this.radius() * Math.sin(angle), this.axisV());
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Linear3dc other) {
		return IntersectionResults3d
				.linear(this.equation().clipLine(other.equation(), Coordinates3d.EPSILON), Kind.SEGMENT, Segment3d::new);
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
