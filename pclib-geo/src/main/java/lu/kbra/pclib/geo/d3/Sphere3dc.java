package lu.kbra.pclib.geo.d3;

import java.util.List;
import java.util.Optional;

import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.ConicEquation;
import lu.kbra.pclib.geo.internal.Equations;
import lu.kbra.pclib.geo.internal.Equations.SectionSolution;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Sphere3dc extends Shape3dc {

	Vertex3dc center();

	double radius();

	/** Evaluates the normalized sphere equation (zero on the surface). */
	default double cartesianValue(final Vector3dc point) {
		final Vertex3dc center = this.center();
		final double dx = (point.x() - (double) center.x()) / this.radius();
		final double dy = (point.y() - (double) center.y()) / this.radius();
		final double dz = (point.z() - (double) center.z()) / this.radius();
		final double ratio = Math.hypot(Math.hypot(dx, dy), dz);
		return ratio * ratio - 1;
	}

	default Vertex3d at(final double azimuth, final double elevation) {
		final double radial = this.radius() * Math.cos(elevation);
		return new Vertex3d(this.center()).add((radial * Math.cos(azimuth)),
				(radial * Math.sin(azimuth)), (this.radius() * Math.sin(elevation)));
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
		return Coordinates3d.finite(Equations.lineSphere(Coordinates3d.line(other), Coordinates3d.lift(this.center()), this.radius(), Coordinates3d.EPSILON));
	}

	default Result3<None, Vertex3d, Circle3d> intersections(final Plane3dc other) {
		final SectionSolution solution = Equations.sphereSection(Coordinates3d.lift(this.center()), this.radius(), Coordinates3d.lift(other.origin()), Coordinates3d.lift(other.normal()), Coordinates3d.EPSILON);
		switch (solution.kind) {
		case NONE:
			return Result3.first(None.INSTANCE);
		case POINT:
			return Result3.second(Coordinates3d.lower(solution.center));
		case CIRCLE:
			return Result3.third(new Circle3d(Coordinates3d.lower(solution.center), Coordinates3d.lower(solution.normal), solution.radius));
		default:
			throw new AssertionError(solution.kind);
		}
	}

	default Result4<None, Vertex3d, Circle3d, Sphere3d> intersections(final Sphere3dc other) {
		final SectionSolution solution = Equations.spherePair(Coordinates3d.lift(this.center()), this.radius(), Coordinates3d.lift(other.center()), other.radius(), Coordinates3d.EPSILON);
		switch (solution.kind) {
		case NONE:
			return Result4.first(None.INSTANCE);
		case POINT:
			return Result4.second(Coordinates3d.lower(solution.center));
		case CIRCLE:
			return Result4.third(new Circle3d(Coordinates3d.lower(solution.center), Coordinates3d.lower(solution.normal), solution.radius));
		case COINCIDENT:
			return Result4.fourth(new Sphere3d(this.center(), this.radius()));
		default:
			throw new AssertionError(solution.kind);
		}
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Circle3dc other) {
		final ConicEquation equation = Coordinates3d.conic(other);
		final SectionSolution solution = Equations.sphereSection(Coordinates3d.lift(this.center()), this.radius(),
				equation.center, equation.normal, Coordinates3d.EPSILON);
		switch (solution.kind) {
		case NONE:
			return Result4.first(None.INSTANCE);
		case POINT:
			return equation.contains(solution.center, false, Coordinates3d.EPSILON)
					? Result4.second(Coordinates3d.lower(solution.center)) : Result4.first(None.INSTANCE);
		case CIRCLE:
			return new Circle3d(Coordinates3d.lower(solution.center), Coordinates3d.lower(solution.normal), solution.radius).intersections(other);
		default:
			throw new AssertionError(solution.kind);
		}
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Ellipse3dc other) {
		final ConicEquation equation = Coordinates3d.conic(other);
		final SectionSolution solution = Equations.sphereSection(Coordinates3d.lift(this.center()), this.radius(),
				equation.center, equation.normal, Coordinates3d.EPSILON);
		switch (solution.kind) {
		case NONE:
			return Result4.first(None.INSTANCE);
		case POINT:
			return equation.contains(solution.center, false, Coordinates3d.EPSILON)
					? Result4.second(Coordinates3d.lower(solution.center)) : Result4.first(None.INSTANCE);
		case CIRCLE:
			return new Circle3d(Coordinates3d.lower(solution.center), Coordinates3d.lower(solution.normal), solution.radius).intersections(other);
		default:
			throw new AssertionError(solution.kind);
		}
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Disk3dc other) {
		throw new UnsupportedOperationException("Sphere–disk intersections can contain arcs");
	}
}
