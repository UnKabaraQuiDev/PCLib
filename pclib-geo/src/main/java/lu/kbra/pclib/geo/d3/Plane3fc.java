package lu.kbra.pclib.geo.d3;

import java.util.List;
import java.util.Optional;

import org.joml.Vector3d;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.internal.Equations;
import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.internal.MathSolver.AffineSolution;
import lu.kbra.pclib.geo.internal.MathSolver.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Plane3fc extends Shape3fc {

	Vertex3fc origin();

	Vector3fc normal();

	default double cartesianValue(final Vector3fc point) {
		return Equations.planeValue(Coordinates3f.lift(this.origin()), Coordinates3f.lift(this.normal()), Coordinates3f.lift(point));
	}

	default Vertex3f at(final float u, final float v) {
		final Vector3d normal = Coordinates3f.lift(this.normal());
		final Vector3d axis = Equations.tangent(normal);
		final Vector3d point = Coordinates3f.lift(this.origin()).fma(u, axis).fma(v, normal.cross(axis, new Vector3d()));
		return Coordinates3f.lower(point);
	}

	/** Returns a line when the two planes meet along a line. */
	default Optional<Line3f> intersectionLine(final Plane3fc other) {
		return this.intersections(other).secondOption();
	}

	@Override
	default boolean contains(final Vector3fc point) {
		return Math.abs(this.cartesianValue(point)) <= Coordinates3f.EPSILON;
	}

	default Result3<None, Vertex3f, Line3f> intersections(final Line3fc other) {
		final LinearIntersection solution = Equations.linePlane(Coordinates3f.line(other), Coordinates3f.lift(this.origin()), Coordinates3f.lift(this.normal()), Coordinates3f.EPSILON);
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3f.lower(solution.first));
		}
		return Result3.third(new Line3f(Coordinates3f.lower(solution.first), Coordinates3f.lower(solution.second)));
	}

	default Result3<None, Vertex3f, Ray3f> intersections(final Ray3fc other) {
		final LinearIntersection solution = Equations.linePlane(Coordinates3f.line(other), Coordinates3f.lift(this.origin()), Coordinates3f.lift(this.normal()), Coordinates3f.EPSILON);
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3f.lower(solution.first));
		}
		return Result3.third(new Ray3f(Coordinates3f.lower(solution.first), Coordinates3f.lower(solution.second)));
	}

	default Result3<None, Vertex3f, Segment3f> intersections(final Segment3fc other) {
		final LinearIntersection solution = Equations.linePlane(Coordinates3f.line(other), Coordinates3f.lift(this.origin()), Coordinates3f.lift(this.normal()), Coordinates3f.EPSILON);
		if (solution == null) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind == LinearIntersection.Kind.POINT) {
			return Result3.second(Coordinates3f.lower(solution.first));
		}
		return Result3.third(new Segment3f(Coordinates3f.lower(solution.first), Coordinates3f.lower(solution.second)));
	}

	default Result3<None, Line3f, Plane3f> intersections(final Plane3fc other) {
		final Vector3d origin = Coordinates3f.lift(this.origin());
		final AffineSolution solution = Equations.planeSystem(origin, Coordinates3f.lift(this.normal()),
				Coordinates3f.lift(other.origin()), Coordinates3f.lift(other.normal()), Coordinates3f.EPSILON);
		if (solution.kind() == Kind.NONE) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.degreesOfFreedom() == 1) {
			return Result3.second(new Line3f(Coordinates3f.lower(Equations.affineOrigin(origin, solution)),
					Coordinates3f.lower(Equations.affineDirection(solution))));
		}
		return Result3.third(new Plane3f(this.origin(), this.normal()));
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Circle3fc other) {
		final Result3<None, Line3f, Plane3f> planes = this.intersections(new Plane3f(other.center(), other.normal()));
		return planes.fold(Result4::first,
				line -> other.intersections(line).fold(Result4::first, Result4::second, Result4::third),
				plane -> Result4.fourth(new Circle3f(other.center(), other.normal(), other.radius())));
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Ellipse3f> intersections(final Ellipse3fc other) {
		final Result3<None, Line3f, Plane3f> planes = this.intersections(new Plane3f(other.center(), other.normal()));
		return planes.fold(Result4::first,
				line -> other.intersections(line).fold(Result4::first, Result4::second, Result4::third),
				plane -> Result4.fourth(new Ellipse3f(other.center(), other.normal(), other.axisU(), other.radiusU(), other.radiusV())));
	}

	default Result4<None, Vertex3f, Segment3f, Disk3f> intersections(final Disk3fc other) {
		final Result3<None, Line3f, Plane3f> planesResult = this.intersections(new Plane3f(other.center(), other.normal()));
		return planesResult.fold(Result4::first,
				line -> other.intersections(line).fold(Result4::first, Result4::second, Result4::third),
				plane -> Result4.fourth(new Disk3f(other.center(), other.normal(), other.radius())));
	}

	default Result3<None, Vertex3f, Circle3f> intersections(final Sphere3fc other) {
		return other.intersections(this);
	}
}
