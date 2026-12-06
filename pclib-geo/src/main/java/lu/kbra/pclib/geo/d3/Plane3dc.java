package lu.kbra.pclib.geo.d3;

import java.util.List;
import java.util.Optional;

import org.joml.Vector3dc;

import lu.kbra.pclib.geo.equation.LinearIntersection;
import lu.kbra.pclib.geo.equation.ParametricLine;
import lu.kbra.pclib.geo.equation.PlaneEquation;
import lu.kbra.pclib.geo.equation.PlaneIntersection;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

public interface Plane3dc extends Shape3dc {

	@Override
	default PlaneEquation equation() {
		return new PlaneEquation(this.origin(), this.normal());
	}

	Vertex3dc origin();

	Vector3dc normal();

	default double cartesianValue(final Vector3dc point) {
		return this.equation().cartesianValue(point);
	}

	default Vertex3d at(final double u, final double v) {
		return Coordinates3d.lower(this.equation().at(u, v));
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
		return IntersectionResults3d
				.linear(this.equation().intersect(other.equation(), Coordinates3d.EPSILON), LinearIntersection.Kind.LINE, Line3d::new);
	}

	default Result3<None, Vertex3d, Ray3d> intersections(final Ray3dc other) {
		return IntersectionResults3d
				.linear(this.equation().intersect(other.equation(), Coordinates3d.EPSILON), LinearIntersection.Kind.RAY, Ray3d::new);
	}

	default Result3<None, Vertex3d, Segment3d> intersections(final Segment3dc other) {
		return IntersectionResults3d.linear(this.equation().intersect(other.equation(), Coordinates3d.EPSILON),
				LinearIntersection.Kind.SEGMENT,
				Segment3d::new);
	}

	default Result3<None, Line3d, Plane3d> intersections(final Plane3dc other) {
		final PlaneIntersection solution = this.equation().intersect(other.equation(), Coordinates3d.EPSILON);
		if (solution.kind() == PlaneIntersection.Kind.NONE) {
			return Result3.first(None.INSTANCE);
		}
		if (solution.kind() == PlaneIntersection.Kind.LINE) {
			final ParametricLine line = solution.line();
			return Result3.second(new Line3d(Coordinates3d.lower(line.at(0)), Coordinates3d.lower(line.direction())));
		}
		return Result3.third(new Plane3d(this.origin(), this.normal()));
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Circle3d> intersections(final Circle3dc other) {
		final PlaneIntersection solution = this.equation().intersect(other.equation().plane(), Coordinates3d.EPSILON);
		if (solution.kind() == PlaneIntersection.Kind.NONE) {
			return Result4.first(None.INSTANCE);
		}
		if (solution.kind() == PlaneIntersection.Kind.COINCIDENT) {
			return Result4.fourth(new Circle3d(other.center(), other.normal(), other.radius()));
		}
		return IntersectionResults3d.points(other.equation().intersect(solution.line(), Coordinates3d.EPSILON))
				.fold(Result4::first, Result4::second, Result4::third);
	}

	default Result4<None, Vertex3d, List<Vertex3d>, Ellipse3d> intersections(final Ellipse3dc other) {
		final PlaneIntersection solution = this.equation().intersect(other.equation().plane(), Coordinates3d.EPSILON);
		if (solution.kind() == PlaneIntersection.Kind.NONE) {
			return Result4.first(None.INSTANCE);
		}
		if (solution.kind() == PlaneIntersection.Kind.COINCIDENT) {
			return Result4.fourth(new Ellipse3d(other.center(), other.normal(), other.axisU(), other.radiusU(), other.radiusV()));
		}
		return IntersectionResults3d.points(other.equation().intersect(solution.line(), Coordinates3d.EPSILON))
				.fold(Result4::first, Result4::second, Result4::third);
	}

	default Result4<None, Vertex3d, Segment3d, Disk3d> intersections(final Disk3dc other) {
		final PlaneIntersection solution = this.equation().intersect(other.equation().plane(), Coordinates3d.EPSILON);
		if (solution.kind() == PlaneIntersection.Kind.NONE) {
			return Result4.first(None.INSTANCE);
		}
		if (solution.kind() == PlaneIntersection.Kind.COINCIDENT) {
			return Result4.fourth(new Disk3d(other.center(), other.normal(), other.radius()));
		}
		return IntersectionResults3d
				.linear(other.equation().clipLine(solution.line(), Coordinates3d.EPSILON), LinearIntersection.Kind.SEGMENT, Segment3d::new)
				.fold(Result4::first, Result4::second, Result4::third);
	}

	default Result3<None, Vertex3d, Circle3d> intersections(final Sphere3dc other) {
		return other.intersections(this);
	}
}
