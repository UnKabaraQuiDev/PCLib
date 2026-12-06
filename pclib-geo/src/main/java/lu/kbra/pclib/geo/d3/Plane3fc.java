package lu.kbra.pclib.geo.d3;

import java.util.Optional;

import org.joml.Vector3d;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.internal.Equations;

public interface Plane3fc extends Shape3fc {

	Vertex3fc origin();

	Vector3fc normal();

	default double cartesianValue(final Vector3fc point) {
		return Equations.planeValue(Intersections3f.lift(this.origin()), Intersections3f.lift(this.normal()), Intersections3f.lift(point));
	}

	default Vertex3f at(final float u, final float v) {
		final Vector3d normal = Intersections3f.lift(this.normal());
		final Vector3d axis = Equations.tangent(normal);
		final Vector3d point = Intersections3f.lift(this.origin()).fma(u, axis).fma(v, normal.cross(axis, new Vector3d()));
		return Intersections3f.lower(point);
	}

	/** Returns the common line of two independent planes, if they intersect. */
	default Optional<Line3f> intersectionLine(final Plane3fc other) {
		final Vector3d[] line = Equations.planeLine(Intersections3f.lift(this.origin()), Intersections3f.lift(this.normal()),
				Intersections3f.lift(other.origin()), Intersections3f.lift(other.normal()), Intersections3f.EPSILON);
		return line.length == 0 ? Optional.empty()
				: Optional.of(new Line3f(Intersections3f.lower(line[0]), Intersections3f.lower(line[1])));
	}

	@Override
	default boolean contains(final Vector3fc point) {
		return Math.abs(this.cartesianValue(point)) <= Intersections3f.EPSILON;
	}
}
