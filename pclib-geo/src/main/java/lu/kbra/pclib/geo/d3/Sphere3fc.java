package lu.kbra.pclib.geo.d3;

import java.util.Optional;

import org.joml.Vector3fc;

import lu.kbra.pclib.geo.internal.Equations;

public interface Sphere3fc extends Shape3fc {

	Vertex3fc center();

	float radius();

	/** Evaluates the normalized sphere equation (zero on the surface). */
	default double cartesianValue(final Vector3fc point) {
		final Vertex3fc center = this.center();
		final double dx = (point.x() - (double) center.x()) / this.radius();
		final double dy = (point.y() - (double) center.y()) / this.radius();
		final double dz = (point.z() - (double) center.z()) / this.radius();
		final double ratio = Math.hypot(Math.hypot(dx, dy), dz);
		return ratio * ratio - 1;
	}

	default Vertex3f at(final float azimuth, final float elevation) {
		final double radial = this.radius() * Math.cos(elevation);
		return new Vertex3f(this.center()).add((float) (radial * Math.cos(azimuth)),
				(float) (radial * Math.sin(azimuth)), (float) (this.radius() * Math.sin(elevation)));
	}

	/** Returns a nondegenerate circular section. Tangencies are available through intersections. */
	default Optional<Circle3f> intersectionCircle(final Plane3fc plane) {
		return Intersections3f.circle(Equations.sphereSection(Intersections3f.lift(this.center()), this.radius(),
				Intersections3f.lift(plane.origin()), Intersections3f.lift(plane.normal()), Intersections3f.EPSILON));
	}

	/** Returns a nondegenerate circular intersection. Tangencies are available through intersections. */
	default Optional<Circle3f> intersectionCircle(final Sphere3fc other) {
		return Intersections3f.circle(Equations.sphereCircle(Intersections3f.lift(this.center()), this.radius(),
				Intersections3f.lift(other.center()), other.radius(), Intersections3f.EPSILON));
	}

	@Override
	default boolean contains(final Vector3fc point) {
		return Math.abs(this.cartesianValue(point)) <= Intersections3f.EPSILON;
	}
}
