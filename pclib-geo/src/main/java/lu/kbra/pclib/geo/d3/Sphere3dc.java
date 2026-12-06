package lu.kbra.pclib.geo.d3;

import java.util.Optional;

import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.Equations;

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

	/** Returns a nondegenerate circular section. Tangencies are available through intersections. */
	default Optional<Circle3d> intersectionCircle(final Plane3dc plane) {
		return Intersections3d.circle(Equations.sphereSection(Intersections3d.lift(this.center()), this.radius(),
				Intersections3d.lift(plane.origin()), Intersections3d.lift(plane.normal()), Intersections3d.EPSILON));
	}

	/** Returns a nondegenerate circular intersection. Tangencies are available through intersections. */
	default Optional<Circle3d> intersectionCircle(final Sphere3dc other) {
		return Intersections3d.circle(Equations.sphereCircle(Intersections3d.lift(this.center()), this.radius(),
				Intersections3d.lift(other.center()), other.radius(), Intersections3d.EPSILON));
	}

	@Override
	default boolean contains(final Vector3dc point) {
		return Math.abs(this.cartesianValue(point)) <= Intersections3d.EPSILON;
	}
}
