package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.equation.ConicEquation;

public interface Conic3dc extends Shape3dc {

	@Override
	default ConicEquation equation() {
		return new ConicEquation(3, this.filled(), this.center(), this.normal(), this.axisU(), this.radiusU(), this.radiusV());
	}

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
		return new Vertex3d(this.center()).fma(this.radiusU() * Math.cos(angle), this.axisU())
				.fma(this.radiusV() * Math.sin(angle), this.axisV());
	}

	/** Evaluates the normalized Cartesian conic equation in the local plane. */
	default double cartesianValue(final Vector3dc point) {
		return this.equation().cartesianValue(point);
	}

	@Override
	default boolean contains(final Vector3dc point) {
		return this.equation().contains(point, Coordinates3d.EPSILON);
	}
}
