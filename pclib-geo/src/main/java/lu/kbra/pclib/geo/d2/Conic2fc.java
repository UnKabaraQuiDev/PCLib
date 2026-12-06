package lu.kbra.pclib.geo.d2;

import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.joml.Vector3d;

import lu.kbra.pclib.geo.equation.ConicEquation;

public interface Conic2fc extends Shape2fc {

	@Override
	default ConicEquation equation() {
		return new ConicEquation(2,
				this.filled(),
				Coordinates2f.lift(this.center()),
				new Vector3d(0, 0, 1),
				Coordinates2f.lift(this.axisU()),
				this.radiusU(),
				this.radiusV());
	}

	Vertex2fc center();

	Vector2fc axisU();

	float radiusU();

	float radiusV();

	boolean filled();

	default Vector2fc axisV() {
		final Vector2fc axis = this.axisU();
		return new Vector2f(-axis.y(), axis.x());
	}

	default Vertex2f boundaryAt(final float angle) {
		return new Vertex2f(this.center()).fma((float) (this.radiusU() * Math.cos(angle)), this.axisU())
				.fma((float) (this.radiusV() * Math.sin(angle)), this.axisV());
	}

	/** Evaluates the normalized Cartesian conic equation in the local plane. */
	default double cartesianValue(final Vector2fc point) {
		return this.equation().cartesianValue(Coordinates2f.lift(point));
	}

	@Override
	default boolean contains(final Vector2fc point) {
		return this.equation().contains(Coordinates2f.lift(point), Coordinates2f.EPSILON);
	}
}
