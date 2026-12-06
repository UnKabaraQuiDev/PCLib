package lu.kbra.pclib.geo.d2;

import org.joml.Vector2f;
import org.joml.Vector2fc;

import lu.kbra.pclib.geo.equation.ConicEquation;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Circle2f implements Circle2fc {

	private ConicEquation cachedEquation;
	private final Vertex2f center = new Vertex2f();
	private float radius;

	public Circle2f(final Vector2fc center, final float radius) {
		this.set(center, radius);
	}

	public Circle2f set(final Vector2fc center, final float radius) {
		VectorMath.requireFinite(Coordinates2f.lift(center));
		ConicEquation.validateRadius(radius);
		this.center.set(center);
		this.radius = radius;
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2fc center() {
		return new Vertex2f(this.center);
	}

	@Override
	public Vector2fc axisU() {
		return new Vector2f(1, 0);
	}

	@Override
	public float radius() {
		return this.radius;
	}

	@Override
	public ConicEquation equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Circle2fc.super.equation();
		}
		return this.cachedEquation;
	}
}
