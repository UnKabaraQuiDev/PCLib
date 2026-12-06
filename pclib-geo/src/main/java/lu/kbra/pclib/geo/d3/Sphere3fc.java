package lu.kbra.pclib.geo.d3;

import java.util.List;
import java.util.Optional;

import org.joml.Vector3fc;

import lu.kbra.pclib.geo.equation.SectionSolution;
import lu.kbra.pclib.geo.equation.SphereEquation;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Sphere3fc extends Shape3fc {

	@Override
	default SphereEquation equation() {
		return new SphereEquation(Coordinates3f.lift(this.center()), this.radius());
	}

	Vertex3fc center();

	float radius();

	/** Evaluates the normalized sphere equation (zero on the surface). */
	default double cartesianValue(final Vector3fc point) {
		return this.equation().cartesianValue(Coordinates3f.lift(point));
	}

	default Vertex3f at(final float azimuth, final float elevation) {
		final double radial = this.radius() * Math.cos(elevation);
		return new Vertex3f(this.center()).add((float) (radial * Math.cos(azimuth)),
				(float) (radial * Math.sin(azimuth)),
				(float) (this.radius() * Math.sin(elevation)));
	}

	/** Returns a nondegenerate circular section. */
	default Optional<Circle3f> intersectionCircle(final Plane3fc plane) {
		return this.intersections(plane).thirdOption();
	}

	/** Returns a nondegenerate circular intersection. */
	default Optional<Circle3f> intersectionCircle(final Sphere3fc other) {
		return this.intersections(other).thirdOption();
	}

	@Override
	default boolean contains(final Vector3fc point) {
		return Math.abs(this.cartesianValue(point)) <= Coordinates3f.EPSILON;
	}

	default Result3<None, Vertex3f, List<Vertex3f>> intersections(final Linear3fc other) {
		return IntersectionResults3f.points(this.equation().intersect(other.equation(), Coordinates3f.EPSILON));
	}

	default Result3<None, Vertex3f, Circle3f> intersections(final Plane3fc other) {
		final SectionSolution solution = this.equation().intersect(other.equation(), Coordinates3f.EPSILON);
		switch (solution.kind()) {
		case NONE:
			return Result3.first(None.INSTANCE);
		case POINT:
			return Result3.second(Coordinates3f.lower(solution.center()));
		case CIRCLE:
			return Result3.third(new Circle3f(Coordinates3f.lower(solution.center()),
					Coordinates3f.lower(solution.normal()),
					(float) solution.radius()));
		default:
			throw new AssertionError(solution.kind());
		}
	}

	default Result4<None, Vertex3f, Circle3f, Sphere3f> intersections(final Sphere3fc other) {
		final SectionSolution solution = this.equation().intersect(other.equation(), Coordinates3f.EPSILON);
		switch (solution.kind()) {
		case NONE:
			return Result4.first(None.INSTANCE);
		case POINT:
			return Result4.second(Coordinates3f.lower(solution.center()));
		case CIRCLE:
			return Result4.third(new Circle3f(Coordinates3f.lower(solution.center()),
					Coordinates3f.lower(solution.normal()),
					(float) solution.radius()));
		case COINCIDENT:
			return Result4.fourth(new Sphere3f(this.center(), this.radius()));
		default:
			throw new AssertionError(solution.kind());
		}
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Circle3fc other) {
		return IntersectionResults3f.conic(this.equation().intersect(other.equation(), Coordinates3f.EPSILON),
				() -> new Circle3f(other.center(), other.normal(), other.radiusU()));
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Ellipse3fc other) {
		return IntersectionResults3f.conic(this.equation().intersect(other.equation(), Coordinates3f.EPSILON),
				() -> new Circle3f(other.center(), other.normal(), other.radiusU()));
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Disk3fc other) {
		throw new UnsupportedOperationException("Sphere–disk intersections can contain arcs");
	}
}
