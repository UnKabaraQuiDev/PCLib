package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.Equations;

public interface Conic3dc extends Shape3dc {

	Vertex3dc center();

	Vector3dc axisU();

	Vector3dc normal();

	double radiusU();

	double radiusV();

	boolean filled();

	default Vector3dc axisV() {
		return new Vector3d(this.normal()).cross(this.axisU());
	}

	default Vertex3d boundaryAt(final double angle) {
		return new Vertex3d(this.center())
				.fma((this.radiusU() * Math.cos(angle)), this.axisU())
				.fma((this.radiusV() * Math.sin(angle)), this.axisV());
	}

	/** Evaluates the normalized Cartesian conic equation in the local plane. */
	default double cartesianValue(final Vector3dc point) {
		return Equations.ellipseValue(Intersections3d.lift(this.center()), Intersections3d.lift(this.axisU()),
				Intersections3d.lift(this.axisV()), this.radiusU(), this.radiusV(), Intersections3d.lift(point));
	}

	@Override
	default boolean contains(final Vector3dc point) {
		if (Math.abs(Equations.planeValue(Intersections3d.lift(this.center()), Intersections3d.lift(this.normal()),
				Intersections3d.lift(point))) > Intersections3d.EPSILON) {
			return false;
		}
		final double value = this.cartesianValue(point);
		return this.filled() ? value <= Intersections3d.EPSILON : Math.abs(value) <= Intersections3d.EPSILON;
	}
}
