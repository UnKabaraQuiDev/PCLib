package lu.kbra.pclib.geo.d3;

import org.joml.Vector3fc;

import lu.kbra.pclib.geo.equation.SphereEquation;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Sphere3f implements Sphere3fc {

	private SphereEquation cachedEquation;

	private final Vertex3f center = new Vertex3f();
	private float radius;

	public Sphere3f(final Vector3fc center, final float radius) {
		this.set(center, radius);
	}

	public Sphere3f set(final Vector3fc center, final float radius) {
		VectorMath.requireFinite(Coordinates3f.lift(center));
		SphereEquation.validateRadius(radius);
		this.center.set(center);
		this.radius = radius;
		this.cachedEquation = null;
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

	@Override
	public SphereEquation equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Sphere3fc.super.equation();
		}
		return this.cachedEquation;
	}
}
