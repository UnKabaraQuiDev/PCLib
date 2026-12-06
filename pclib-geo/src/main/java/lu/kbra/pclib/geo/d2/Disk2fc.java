package lu.kbra.pclib.geo.d2;

import java.util.List;

import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

public interface Disk2fc extends Conic2fc {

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
		return true;
	}

	/** The radial parameter ranges from zero at the center to one at the boundary. */
	default Vertex2f at(final float angle, final float radial) {
		if (!(radial >= 0 && radial <= 1)) {
			throw new IllegalArgumentException("Radial parameter must be in [0, 1]");
		}
		return new Vertex2f(this.center()).fma((float) (radial * this.radius() * Math.cos(angle)), this.axisU())
				.fma((float) (radial * this.radius() * Math.sin(angle)), this.axisV());
	}

	default Result3<None, Vertex2f, Segment2f> intersections(final Linear2fc other) {
		return IntersectionResults2f
				.linear(this.equation().clipLine(other.equation(), Coordinates2f.EPSILON), Kind.SEGMENT, Segment2f::new);
	}

	default Result3<None, Vertex2f, List<Vertex2f>> intersections(final Circle2fc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex2f, List<Vertex2f>> intersections(final Ellipse2fc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex2f, Segment2f> intersections(final Disk2fc other) {
		throw new UnsupportedOperationException("Disk–disk intersection is not implemented");
	}
}
