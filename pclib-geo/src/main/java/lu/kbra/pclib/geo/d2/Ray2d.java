package lu.kbra.pclib.geo.d2;

import org.joml.Vector2d;
import org.joml.Vector2dc;

import lu.kbra.pclib.geo.equation.ParametricLine;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Ray2d implements Ray2dc {

	private ParametricLine cachedEquation;

	private final Vertex2d origin = new Vertex2d();
	private final Vector2d direction = new Vector2d();

	public Ray2d(final Vector2dc origin, final Vector2dc direction) {
		this.set(origin, direction);
	}

	public Ray2d set(final Vector2dc origin, final Vector2dc direction) {
		final Vector2d displacement = new Vector2d(direction);
		VectorMath.requireFinite(Coordinates2d.lift(origin));
		VectorMath.direction(Coordinates2d.lift(displacement));
		this.origin.set(origin);
		this.direction.set(displacement);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2dc origin() {
		return new Vertex2d(this.origin);
	}

	@Override
	public Vector2dc direction() {
		return new Vector2d(this.direction);
	}

	@Override
	public double minParameter() {
		return 0;
	}

	@Override
	public double maxParameter() {
		return Double.POSITIVE_INFINITY;
	}

	@Override
	public ParametricLine equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Ray2dc.super.equation();
		}
		return this.cachedEquation;
	}
}
