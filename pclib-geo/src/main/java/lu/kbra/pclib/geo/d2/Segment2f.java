package lu.kbra.pclib.geo.d2;

import org.joml.Vector2f;
import org.joml.Vector2fc;

import lu.kbra.pclib.geo.equation.ParametricLine;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Segment2f implements Segment2fc {

	private ParametricLine cachedEquation;

	private final Vertex2f origin = new Vertex2f();
	private final Vector2f direction = new Vector2f();

	public Segment2f(final Vector2fc origin, final Vector2fc end) {
		this.set(origin, end);
	}

	public Segment2f set(final Vector2fc origin, final Vector2fc end) {
		final Vector2f displacement = new Vector2f(end).sub(origin);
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
		return 1;
	}

	@Override
	public ParametricLine equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Segment2fc.super.equation();
		}
		return this.cachedEquation;
	}
}
