package lu.kbra.pclib.geo.d3;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.internal.Equations;

public interface Conic3fc extends Shape3fc {

	Vertex3fc center();

	Vector3fc axisU();

	Vector3fc normal();

	float radiusU();

	float radiusV();

	boolean filled();

	default Vector3fc axisV() {
		return new Vector3f(this.normal()).cross(this.axisU());
	}

	default Vertex3f boundaryAt(final float angle) {
		return new Vertex3f(this.center())
				.fma((float) (this.radiusU() * Math.cos(angle)), this.axisU())
				.fma((float) (this.radiusV() * Math.sin(angle)), this.axisV());
	}

	/** Evaluates the normalized Cartesian conic equation in the local plane. */
	default double cartesianValue(final Vector3fc point) {
		return Equations.ellipseValue(Intersections3f.lift(this.center()), Intersections3f.lift(this.axisU()),
				Intersections3f.lift(this.axisV()), this.radiusU(), this.radiusV(), Intersections3f.lift(point));
	}

	@Override
	default boolean contains(final Vector3fc point) {
		if (Math.abs(Equations.planeValue(Intersections3f.lift(this.center()), Intersections3f.lift(this.normal()),
				Intersections3f.lift(point))) > Intersections3f.EPSILON) {
			return false;
		}
		final double value = this.cartesianValue(point);
		return this.filled() ? value <= Intersections3f.EPSILON : Math.abs(value) <= Intersections3f.EPSILON;
	}
}
