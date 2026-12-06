package lu.kbra.pclib.geo.d3;

import org.joml.Vector3fc;

import lu.kbra.pclib.geo.internal.Equations;

public class Sphere3f implements Sphere3fc {

	private final Vertex3f center = new Vertex3f();
	private float radius;

	public Sphere3f(final Vector3fc center, final float radius) {
		this.set(center, radius);
	}

	public Sphere3f set(final Vector3fc center, final float radius) {
		Equations.finite(Intersections3f.lift(center));
		Equations.radius(radius);
		this.center.set(center);
		this.radius = radius;
		return this;
	}

	@Override
	public Vertex3fc center() {
		return new Vertex3f(this.center);
	}

	@Override
	public float radius() {
		return this.radius;
	}
}
