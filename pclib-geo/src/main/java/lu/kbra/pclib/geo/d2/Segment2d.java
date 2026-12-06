package lu.kbra.pclib.geo.d2;

import org.joml.Vector2d;
import org.joml.Vector2dc;

import lu.kbra.pclib.geo.equation.ParametricLine;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Segment2d implements Segment2dc {

	private ParametricLine cachedEquation;

	private final Vertex2d origin = new Vertex2d();
	private final Vector2d direction = new Vector2d();

	public Segment2d(final Vector2dc origin, final Vector2dc end) {
		this.set(origin, end);
	}

	public Segment2d set(final Vector2dc origin, final Vector2dc end) {
		final Vector2d displacement = new Vector2d(end).sub(origin);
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
		return 1;
	}

	@Override
	public ParametricLine equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Segment2dc.super.equation();
		}
		return this.cachedEquation;
	}
}
