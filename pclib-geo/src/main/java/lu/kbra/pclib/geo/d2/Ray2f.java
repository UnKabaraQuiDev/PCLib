package lu.kbra.pclib.geo.d2;

import org.joml.Vector2f;
import org.joml.Vector2fc;

import lu.kbra.pclib.geo.equation.ParametricLine;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Ray2f implements Ray2fc {

	private ParametricLine cachedEquation;

	private final Vertex2f origin = new Vertex2f();
	private final Vector2f direction = new Vector2f();

	public Ray2f(final Vector2fc origin, final Vector2fc direction) {
		this.set(origin, direction);
	}

	public Ray2f set(final Vector2fc origin, final Vector2fc direction) {
		final Vector2f displacement = new Vector2f(direction);
		VectorMath.requireFinite(Coordinates2f.lift(origin));
		VectorMath.direction(Coordinates2f.lift(displacement));
		this.origin.set(origin);
		this.direction.set(displacement);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2fc origin() {
		return new Vertex2f(this.origin);
	}

	@Override
	public Vector2fc direction() {
		return new Vector2f(this.direction);
	}

	@Override
	public float minParameter() {
		return 0;
	}

	@Override
	public float maxParameter() {
		return Float.POSITIVE_INFINITY;
	}

	@Override
	public ParametricLine equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Ray2fc.super.equation();
		}
		return this.cachedEquation;
	}
}
