package lu.kbra.pclib.geo.d3;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.equation.ParametricLine;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Line3f implements Line3fc {

	private ParametricLine cachedEquation;

	private final Vertex3f origin = new Vertex3f();
	private final Vector3f direction = new Vector3f();

	public Line3f(final Vector3fc origin, final Vector3fc direction) {
		this.set(origin, direction);
	}

	public Line3f set(final Vector3fc origin, final Vector3fc direction) {
		final Vector3f displacement = new Vector3f(direction);
		VectorMath.requireFinite(Coordinates3f.lift(origin));
		VectorMath.direction(Coordinates3f.lift(displacement));
		this.origin.set(origin);
		this.direction.set(displacement);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3fc origin() {
		return new Vertex3f(this.origin);
	}

	@Override
	public Vector3fc direction() {
		return new Vector3f(this.direction);
	}

	@Override
	public float minParameter() {
		return Float.NEGATIVE_INFINITY;
	}

	@Override
	public float maxParameter() {
		return Float.POSITIVE_INFINITY;
	}

	@Override
	public ParametricLine equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Line3fc.super.equation();
		}
		return this.cachedEquation;
	}
}
