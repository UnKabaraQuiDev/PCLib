package lu.kbra.pclib.geo.d2;

import org.joml.Vector2f;
import org.joml.Vector2fc;

import lu.kbra.pclib.geo.internal.Equations;

public interface Conic2fc extends Shape2fc {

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
		return new Vertex2f(this.center())
				.fma((float) (this.radiusU() * Math.cos(angle)), this.axisU())
				.fma((float) (this.radiusV() * Math.sin(angle)), this.axisV());
	}

	/** Evaluates the normalized Cartesian conic equation in the local plane. */
	default double cartesianValue(final Vector2fc point) {
		return Equations.ellipseValue(Intersections2f.lift(this.center()), Intersections2f.lift(this.axisU()),
				Intersections2f.lift(this.axisV()), this.radiusU(), this.radiusV(), Intersections2f.lift(point));
	}

	@Override
	default boolean contains(final Vector2fc point) {
		final double value = this.cartesianValue(point);
		return this.filled() ? value <= Intersections2f.EPSILON : Math.abs(value) <= Intersections2f.EPSILON;
	}
}
