package lu.kbra.pclib.geo.d2;

import org.joml.Vector2d;
import org.joml.Vector2dc;

import lu.kbra.pclib.geo.equation.ConicEquation;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Circle2d implements Circle2dc {

	private ConicEquation cachedEquation;
	private final Vertex2d center = new Vertex2d();
	private double radius;

	public Circle2d(final Vector2dc center, final double radius) {
		this.set(center, radius);
	}

	public Circle2d set(final Vector2dc center, final double radius) {
		VectorMath.requireFinite(Coordinates2d.lift(center));
		ConicEquation.validateRadius(radius);
		this.center.set(center);
		this.radius = radius;
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2dc center() {
		return new Vertex2d(this.center);
	}

	@Override
	public Vector2dc axisU() {
		return new Vector2d(1, 0);
	}

	@Override
	public double radius() {
		return this.radius;
	}

	@Override
	public ConicEquation equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Circle2dc.super.equation();
		}
		return this.cachedEquation;
	}
}
