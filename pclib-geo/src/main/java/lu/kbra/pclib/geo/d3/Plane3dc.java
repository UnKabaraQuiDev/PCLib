package lu.kbra.pclib.geo.d3;

import java.util.Optional;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.Equations;

public interface Plane3dc extends Shape3dc {

	Vertex3dc origin();

	Vector3dc normal();

	default double cartesianValue(final Vector3dc point) {
		return Equations.planeValue(Intersections3d.lift(this.origin()), Intersections3d.lift(this.normal()), Intersections3d.lift(point));
	}

	default Vertex3d at(final double u, final double v) {
		final Vector3d normal = Intersections3d.lift(this.normal());
		final Vector3d axis = Equations.tangent(normal);
		final Vector3d point = Intersections3d.lift(this.origin()).fma(u, axis).fma(v, normal.cross(axis, new Vector3d()));
		return Intersections3d.lower(point);
	}

	/** Returns the common line of two independent planes, if they intersect. */
	default Optional<Line3d> intersectionLine(final Plane3dc other) {
		final Vector3d[] line = Equations.planeLine(Intersections3d.lift(this.origin()), Intersections3d.lift(this.normal()),
				Intersections3d.lift(other.origin()), Intersections3d.lift(other.normal()), Intersections3d.EPSILON);
		return line.length == 0 ? Optional.empty()
				: Optional.of(new Line3d(Intersections3d.lower(line[0]), Intersections3d.lower(line[1])));
	}

	@Override
	default boolean contains(final Vector3dc point) {
		return Math.abs(this.cartesianValue(point)) <= Intersections3d.EPSILON;
	}
}
