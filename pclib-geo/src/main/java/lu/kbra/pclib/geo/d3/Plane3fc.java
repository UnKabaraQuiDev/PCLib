package lu.kbra.pclib.geo.d3;

import java.util.List;
import java.util.Optional;

import org.joml.Vector3fc;

import lu.kbra.pclib.geo.equation.LinearIntersection;
import lu.kbra.pclib.geo.equation.ParametricLine;
import lu.kbra.pclib.geo.equation.PlaneEquation;
import lu.kbra.pclib.geo.equation.PlaneIntersection;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Plane3fc extends Shape3fc {

	@Override
	default PlaneEquation equation() {
		return new PlaneEquation(Coordinates3f.lift(this.origin()), Coordinates3f.lift(this.normal()));
	}

	Vertex3fc origin();

	Vector3fc normal();

	default double cartesianValue(final Vector3fc point) {
		return this.equation().cartesianValue(Coordinates3f.lift(point));
	}

	default Vertex3f at(final float u, final float v) {
		return Coordinates3f.lower(this.equation().at(u, v));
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
		return IntersectionResults3f
				.linear(this.equation().intersect(other.equation(), Coordinates3f.EPSILON), LinearIntersection.Kind.LINE, Line3f::new);
	}

	default Result3<None, Vertex3f, Ray3f> intersections(final Ray3fc other) {
		return IntersectionResults3f
				.linear(this.equation().intersect(other.equation(), Coordinates3f.EPSILON), LinearIntersection.Kind.RAY, Ray3f::new);
	}

	default Result3<None, Vertex3f, Segment3f> intersections(final Segment3fc other) {
		return IntersectionResults3f.linear(this.equation().intersect(other.equation(), Coordinates3f.EPSILON),
				LinearIntersection.Kind.SEGMENT,
				Segment3f::new);
	}

	default Result3<None, Line3f, Plane3f> intersections(final Plane3fc other) {
		final PlaneIntersection solution = this.equation().intersect(other.equation(), Coordinates3f.EPSILON);
		if (solution.kind() == PlaneIntersection.Kind.NONE) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind() == PlaneIntersection.Kind.LINE) {
			final ParametricLine line = solution.line();
			return Result3.second(new Line3f(Coordinates3f.lower(line.at(0)), Coordinates3f.lower(line.direction())));
		}
		return Result3.third(new Plane3f(this.origin(), this.normal()));
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Circle3f> intersections(final Circle3fc other) {
		final PlaneIntersection solution = this.equation().intersect(other.equation().plane(), Coordinates3f.EPSILON);
		if (solution.kind() == PlaneIntersection.Kind.NONE) {
			return Result4.first(None.INSTANCE);
		}
		if (solution.kind() == PlaneIntersection.Kind.COINCIDENT) {
			return Result4.fourth(new Circle3f(other.center(), other.normal(), other.radius()));
		}
		return IntersectionResults3f.points(other.equation().intersect(solution.line(), Coordinates3f.EPSILON))
				.fold(Result4::first, Result4::second, Result4::third);
	}

	default Result4<None, Vertex3f, List<Vertex3f>, Ellipse3f> intersections(final Ellipse3fc other) {
		final PlaneIntersection solution = this.equation().intersect(other.equation().plane(), Coordinates3f.EPSILON);
		if (solution.kind() == PlaneIntersection.Kind.NONE) {
			return Result4.first(None.INSTANCE);
		}
		if (solution.kind() == PlaneIntersection.Kind.COINCIDENT) {
			return Result4.fourth(new Ellipse3f(other.center(), other.normal(), other.axisU(), other.radiusU(), other.radiusV()));
		}
		return IntersectionResults3f.points(other.equation().intersect(solution.line(), Coordinates3f.EPSILON))
				.fold(Result4::first, Result4::second, Result4::third);
	}

	default Result4<None, Vertex3f, Segment3f, Disk3f> intersections(final Disk3fc other) {
		final PlaneIntersection solution = this.equation().intersect(other.equation().plane(), Coordinates3f.EPSILON);
		if (solution.kind() == PlaneIntersection.Kind.NONE) {
			return Result4.first(None.INSTANCE);
		}
		if (solution.kind() == PlaneIntersection.Kind.COINCIDENT) {
			return Result4.fourth(new Disk3f(other.center(), other.normal(), other.radius()));
		}
		return IntersectionResults3f
				.linear(other.equation().clipLine(solution.line(), Coordinates3f.EPSILON), LinearIntersection.Kind.SEGMENT, Segment3f::new)
				.fold(Result4::first, Result4::second, Result4::third);
	}

	default Result3<None, Vertex3f, Circle3f> intersections(final Sphere3fc other) {
		return other.intersections(this);
	}
}
