package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.Equations;

public class Circle3d implements Circle3dc {
	private final Vertex3d center = new Vertex3d();
	private final Vector3d normal = new Vector3d();
	private final Vector3d axisU = new Vector3d();
	private double radius;

	public Circle3d(final Vector3dc center, final Vector3dc normal, final double radius) {
		this.set(center, normal, radius);
	}

	public Circle3d set(final Vector3dc center, final Vector3dc normal, final double radius) {
		Equations.finite(Intersections3d.lift(center));
		Equations.radius(radius);
		final Vector3d unitNormal = Equations.unit(Intersections3d.lift(normal));
		final Vector3d unitAxis = Equations.tangent(unitNormal);
		this.center.set(center);
		this.radius = radius;
		this.normal.set(Intersections3d.lower(unitNormal));
		this.axisU.set(Intersections3d.lower(unitAxis));
		return this;
	}

	@Override
	public Vertex3dc center() {
		return new Vertex3d(this.center);
	}

	@Override
	public Vector3dc axisU() {
		return new Vector3d(this.axisU);
	}

	@Override
	public Vector3dc normal() {
		return new Vector3d(this.normal);
	}

	@Override
	public double radius() {
		return this.radius;
	}
}
