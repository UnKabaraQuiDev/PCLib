package lu.kbra.pclib.geo.d3;

import java.util.List;
import java.util.Optional;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.Equations;
import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.internal.MathSolver.AffineSolution;
import lu.kbra.pclib.geo.internal.MathSolver.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Plane3dc extends Shape3dc {

	Vertex3dc origin();

	Vector3dc normal();

	default double cartesianValue(final Vector3dc point) {
		return Equations.planeValue(Coordinates3d.lift(this.origin()), Coordinates3d.lift(this.normal()), Coordinates3d.lift(point));
	}

	default Vertex3d at(final double u, final double v) {
		final Vector3d normal = Coordinates3d.lift(this.normal());
		final Vector3d axis = Equations.tangent(normal);
		final Vector3d point = Coordinates3d.lift(this.origin()).fma(u, axis).fma(v, normal.cross(axis, new Vector3d()));
		return Coordinates3d.lower(point);
	}

	/** Returns a line when the two planes meet along a line. */
	default Optional<Line3d> intersectionLine(final Plane3dc other) {
		return this.intersections(other).secondOption();
	}

	@Override
	default boolean contains(final Vector3dc point) {
		return Math.abs(this.cartesianValue(point)) <= Coordinates3d.EPSILON;
	}

	default Result3<None, Vertex3d, Line3d> intersections(final Line3dc other) {
		final LinearIntersection solution = Equations.linePlane(Coordinates3d.line(other), Coordinates3d.lift(this.origin()), Coordinates3d.lift(this.normal()), Coordinates3d.EPSILON);
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3d.lower(solution.first));
		}
		return Result3.third(new Line3d(Coordinates3d.lower(solution.first), Coordinates3d.lower(solution.second)));
	}

	default Result3<None, Vertex3d, Ray3d> intersections(final Ray3dc other) {
		final LinearIntersection solution = Equations.linePlane(Coordinates3d.line(other), Coordinates3d.lift(this.origin()), Coordinates3d.lift(this.normal()), Coordinates3d.EPSILON);
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3d.lower(solution.first));
		}
		return Result3.third(new Ray3d(Coordinates3d.lower(solution.first), Coordinates3d.lower(solution.second)));
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Segment3dc other) {
		final LinearIntersection solution = Equations.linePlane(Coordinates3d.line(other), Coordinates3d.lift(this.origin()), Coordinates3d.lift(this.normal()), Coordinates3d.EPSILON);
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3d.lower(solution.first));
		}
		return Result3.third(new Segment3d(Coordinates3d.lower(solution.first), Coordinates3d.lower(solution.second)));
	}

	default Result3<None, Line3d, Plane3d> intersections(final Plane3dc other) {
		final Vector3d origin = Coordinates3d.lift(this.origin());
		final AffineSolution solution = Equations.planeSystem(origin, Coordinates3d.lift(this.normal()),
				Coordinates3d.lift(other.origin()), Coordinates3d.lift(other.normal()), Coordinates3d.EPSILON);
		if (solution.kind() == Kind.NONE) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.degreesOfFreedom() == 1) {
			return Result3.second(new Line3d(Coordinates3d.lower(Equations.affineOrigin(origin, solution)),
					Coordinates3d.lower(Equations.affineDirection(solution))));
		}
		return Result3.third(new Plane3d(this.origin(), this.normal()));
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Circle3dc other) {
		final Result3<None, Line3d, Plane3d> planes = this.intersections(new Plane3d(other.center(), other.normal()));
		return planes.fold(Result4::first,
				line -> other.intersections(line).fold(Result4::first, Result4::second, Result4::third),
				plane -> Result4.fourth(new Circle3d(other.center(), other.normal(), other.radius())));
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Ellipse3d> intersections(final Ellipse3dc other) {
		final Result3<None, Line3d, Plane3d> planes = this.intersections(new Plane3d(other.center(), other.normal()));
		return planes.fold(Result4::first,
				line -> other.intersections(line).fold(Result4::first, Result4::second, Result4::third),
				plane -> Result4.fourth(new Ellipse3d(other.center(), other.normal(), other.axisU(), other.radiusU(), other.radiusV())));
	}

	default Result4<None, Vertex3d, Segment3d, Disk3d> intersections(final Disk3dc other) {
		final Result3<None, Line3d, Plane3d> planesResult = this.intersections(new Plane3d(other.center(), other.normal()));
		return planesResult.fold(Result4::first,
				line -> other.intersections(line).fold(Result4::first, Result4::second, Result4::third),
				plane -> Result4.fourth(new Disk3d(other.center(), other.normal(), other.radius())));
	}

	default Result3<None, Vertex3d, Circle3d> intersections(final Sphere3dc other) {
		return other.intersections(this);
	}
}
