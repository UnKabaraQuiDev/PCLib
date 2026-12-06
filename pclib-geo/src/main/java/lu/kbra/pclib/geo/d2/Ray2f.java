package lu.kbra.pclib.geo.d2;

import org.joml.Vector2f;
import org.joml.Vector2fc;

import lu.kbra.pclib.geo.internal.Equations;

public class Ray2f implements Ray2fc {

	private final Vertex2f origin = new Vertex2f();
	private final Vector2f direction = new Vector2f();

	public Ray2f(final Vector2fc origin, final Vector2fc direction) {
		this.set(origin, direction);
	}

	public Ray2f set(final Vector2fc origin, final Vector2fc direction) {
		final Vector2f displacement = new Vector2f(direction);
		Equations.finite(Intersections2f.lift(origin));
		Equations.direction(Intersections2f.lift(displacement));
		this.origin.set(origin);
		this.direction.set(displacement);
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
}
