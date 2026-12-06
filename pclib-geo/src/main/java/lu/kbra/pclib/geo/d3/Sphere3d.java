package lu.kbra.pclib.geo.d3;

import org.joml.Vector3dc;

import lu.kbra.pclib.geo.equation.SphereEquation;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Sphere3d implements Sphere3dc {

	private SphereEquation cachedEquation;

	private final Vertex3d center = new Vertex3d();
	private double radius;

	public Sphere3d(final Vector3dc center, final double radius) {
		this.set(center, radius);
	}

	public Sphere3d set(final Vector3dc center, final double radius) {
		VectorMath.requireFinite(center);
		SphereEquation.validateRadius(radius);
		this.center.set(center);
		this.radius = radius;
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3dc center() {
		return new Vertex3d(this.center);
	}

	@Override
	public double radius() {
		return this.radius;
	}

	@Override
	public SphereEquation equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Sphere3dc.super.equation();
		}
		return this.cachedEquation;
	}
}
