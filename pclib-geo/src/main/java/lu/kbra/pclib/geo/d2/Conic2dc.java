package lu.kbra.pclib.geo.d2;

import org.joml.Vector2d;
import org.joml.Vector2dc;

import lu.kbra.pclib.geo.internal.Equations;

public interface Conic2dc extends Shape2dc {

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
		return new Vertex2d(this.center())
				.fma((this.radiusU() * Math.cos(angle)), this.axisU())
				.fma((this.radiusV() * Math.sin(angle)), this.axisV());
	}

	/** Evaluates the normalized Cartesian conic equation in the local plane. */
	default double cartesianValue(final Vector2dc point) {
		return Equations.ellipseValue(Intersections2d.lift(this.center()), Intersections2d.lift(this.axisU()),
				Intersections2d.lift(this.axisV()), this.radiusU(), this.radiusV(), Intersections2d.lift(point));
	}

	@Override
	default boolean contains(final Vector2dc point) {
		final double value = this.cartesianValue(point);
		return this.filled() ? value <= Intersections2d.EPSILON : Math.abs(value) <= Intersections2d.EPSILON;
	}
}
