package lu.kbra.pclib.geo.d3;

import java.util.List;

import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Disk3fc extends Conic3fc {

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
	default Vertex3f at(final float angle, final float radial) {
		if (!(radial >= 0 && radial <= 1)) {
			throw new IllegalArgumentException("Radial parameter must be in [0, 1]");
		}
		return new Vertex3f(this.center())
				.fma((float) (radial * this.radius() * Math.cos(angle)), this.axisU())
				.fma((float) (radial * this.radius() * Math.sin(angle)), this.axisV());
	}

	default Result3<None, Vertex3f, Segment3f> intersections(final Linear3fc other) {
		final LinearIntersection solution = Coordinates3f.conic(this).diskWithLine(Coordinates3f.line(other), Coordinates3f.EPSILON);
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3f.lower(solution.first));
		}
		return Result3.third(new Segment3f(Coordinates3f.lower(solution.first), Coordinates3f.lower(solution.second)));
	}

	default Result3<None, Vertex3f, List<Vertex3f>> intersections(final Circle3fc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex3f, List<Vertex3f>> intersections(final Ellipse3fc other) {
		return other.intersections(this);
	}

	default Result3<None, Vertex3f, Segment3f> intersections(final Disk3fc other) {
		throw new UnsupportedOperationException("Disk–disk intersection is not implemented");
	}

	default Result4<None, Vertex3f, Segment3f, Disk3f> intersections(final Plane3fc other) {
		return other.intersections(this);
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Sphere3fc other) {
		return other.intersections(this);
	}
}
