package lu.kbra.pclib.geo.d3;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.equation.ConicEquation;

public interface Conic3fc extends Shape3fc {

	@Override
	default ConicEquation equation() {
		return new ConicEquation(3,
				this.filled(),
				Coordinates3f.lift(this.center()),
				Coordinates3f.lift(this.normal()),
				Coordinates3f.lift(this.axisU()),
				this.radiusU(),
				this.radiusV());
	}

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
		return new Vertex3f(this.center()).fma((float) (this.radiusU() * Math.cos(angle)), this.axisU())
				.fma((float) (this.radiusV() * Math.sin(angle)), this.axisV());
	}

	/** Evaluates the normalized Cartesian conic equation in the local plane. */
	default double cartesianValue(final Vector3fc point) {
		return this.equation().cartesianValue(Coordinates3f.lift(point));
	}

	@Override
	default boolean contains(final Vector3fc point) {
		return this.equation().contains(Coordinates3f.lift(point), Coordinates3f.EPSILON);
	}
}
