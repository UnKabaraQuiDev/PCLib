package lu.kbra.pclib.geo.d3;

import java.util.List;
import java.util.Optional;

import org.joml.Vector3dc;

import lu.kbra.pclib.geo.equation.SectionSolution;
import lu.kbra.pclib.geo.equation.SphereEquation;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Sphere3dc extends Shape3dc {

	@Override
	default SphereEquation equation() {
		return new SphereEquation(this.center(), this.radius());
	}

	Vertex3dc center();

	double radius();

	/** Evaluates the normalized sphere equation (zero on the surface). */
	default double cartesianValue(final Vector3dc point) {
		return this.equation().cartesianValue(point);
	}

	default Vertex3d at(final double azimuth, final double elevation) {
		final double radial = this.radius() * Math.cos(elevation);
		return new Vertex3d(this.center()).add(radial * Math.cos(azimuth), radial * Math.sin(azimuth), this.radius() * Math.sin(elevation));
	}

	/** Returns a nondegenerate circular section. */
	default Optional<Circle3d> intersectionCircle(final Plane3dc plane) {
		return this.intersections(plane).thirdOption();
	}

	/** Returns a nondegenerate circular intersection. */
	default Optional<Circle3d> intersectionCircle(final Sphere3dc other) {
		return this.intersections(other).thirdOption();
	}

	@Override
	default boolean contains(final Vector3dc point) {
		return Math.abs(this.cartesianValue(point)) <= Coordinates3d.EPSILON;
	}

	default Result3<None, Vertex3d, List<Vertex3d>> intersections(final Linear3dc other) {
		return IntersectionResults3d.points(this.equation().intersect(other.equation(), Coordinates3d.EPSILON));
	}

	default Result3<None, Vertex3d, Circle3d> intersections(final Plane3dc other) {
		final SectionSolution solution = this.equation().intersect(other.equation(), Coordinates3d.EPSILON);
		switch (solution.kind()) {
		case NONE:
			return Result3.first(None.INSTANCE);
		case POINT:
			return Result3.second(Coordinates3d.lower(solution.center()));
		case CIRCLE:
			return Result3
					.third(new Circle3d(Coordinates3d.lower(solution.center()), Coordinates3d.lower(solution.normal()), solution.radius()));
		default:
			throw new AssertionError(solution.kind());
		}
	}

	default Result4<None, Vertex3d, Circle3d, Sphere3d> intersections(final Sphere3dc other) {
		final SectionSolution solution = this.equation().intersect(other.equation(), Coordinates3d.EPSILON);
		switch (solution.kind()) {
		case NONE:
			return Result4.first(None.INSTANCE);
		case POINT:
			return Result4.second(Coordinates3d.lower(solution.center()));
		case CIRCLE:
			return Result4
					.third(new Circle3d(Coordinates3d.lower(solution.center()), Coordinates3d.lower(solution.normal()), solution.radius()));
		case COINCIDENT:
			return Result4.fourth(new Sphere3d(this.center(), this.radius()));
		default:
			throw new AssertionError(solution.kind());
		}
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Circle3dc other) {
		return IntersectionResults3d.conic(this.equation().intersect(other.equation(), Coordinates3d.EPSILON),
				() -> new Circle3d(other.center(), other.normal(), other.radiusU()));
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Ellipse3dc other) {
		return IntersectionResults3d.conic(this.equation().intersect(other.equation(), Coordinates3d.EPSILON),
				() -> new Circle3d(other.center(), other.normal(), other.radiusU()));
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Disk3dc other) {
		throw new UnsupportedOperationException("Sphere–disk intersections can contain arcs");
	}
}
