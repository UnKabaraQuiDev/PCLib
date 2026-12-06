package lu.kbra.pclib.geo.d3;

import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.Equations;

public class Sphere3d implements Sphere3dc {

	private final Vertex3d center = new Vertex3d();
	private double radius;

	public Sphere3d(final Vector3dc center, final double radius) {
		this.set(center, radius);
	}

	public Sphere3d set(final Vector3dc center, final double radius) {
		Equations.finite(Intersections3d.lift(center));
		Equations.radius(radius);
		this.center.set(center);
		this.radius = radius;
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
}
