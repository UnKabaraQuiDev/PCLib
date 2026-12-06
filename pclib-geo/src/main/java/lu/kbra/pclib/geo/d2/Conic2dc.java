package lu.kbra.pclib.geo.d2;

import org.joml.Vector2d;
import org.joml.Vector2dc;
import org.joml.Vector3d;

import lu.kbra.pclib.geo.equation.ConicEquation;

public interface Conic2dc extends Shape2dc {

	@Override
	default ConicEquation equation() {
		return new ConicEquation(2,
				this.filled(),
				Coordinates2d.lift(this.center()),
				new Vector3d(0, 0, 1),
				Coordinates2d.lift(this.axisU()),
				this.radiusU(),
				this.radiusV());
	}

	Vertex2dc center();

	Vector2dc axisU();

	double radiusU();

	double radiusV();

	boolean filled();

	default Vector2dc axisV() {
		final Vector2dc axis = this.axisU();
		return new Vector2d(-axis.y(), axis.x());
	}

	default Vertex2d boundaryAt(final double angle) {
		return new Vertex2d(this.center()).fma(this.radiusU() * Math.cos(angle), this.axisU())
				.fma(this.radiusV() * Math.sin(angle), this.axisV());
	}

	/** Evaluates the normalized Cartesian conic equation in the local plane. */
	default double cartesianValue(final Vector2dc point) {
		return this.equation().cartesianValue(Coordinates2d.lift(point));
	}

	@Override
	default boolean contains(final Vector2dc point) {
		return this.equation().contains(Coordinates2d.lift(point), Coordinates2d.EPSILON);
	}
}
