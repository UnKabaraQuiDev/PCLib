package lu.kbra.pclib.geo.d2;

import org.joml.Vector2f;
import org.joml.Vector2fc;

import lu.kbra.pclib.geo.internal.Equations;

public class Disk2f implements Disk2fc {
	private final Vertex2f center = new Vertex2f();
	private float radius;

	public Disk2f(final Vector2fc center, final float radius) {
		this.set(center, radius);
	}

	public Disk2f set(final Vector2fc center, final float radius) {
		Equations.finite(Intersections2f.lift(center));
		Equations.radius(radius);
		this.center.set(center);
		this.radius = radius;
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
}
