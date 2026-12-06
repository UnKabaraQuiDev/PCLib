package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.equation.ConicEquation;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Circle3d implements Circle3dc {

	private ConicEquation cachedEquation;
	private final Vertex3d center = new Vertex3d();
	private final Vector3d normal = new Vector3d();
	private final Vector3d axisU = new Vector3d();
	private double radius;

	public Circle3d(final Vector3dc center, final Vector3dc normal, final double radius) {
		this.set(center, normal, radius);
	}

	public Circle3d set(final Vector3dc center, final Vector3dc normal, final double radius) {
		VectorMath.requireFinite(center);
		ConicEquation.validateRadius(radius);
		final Vector3d unitNormal = VectorMath.unit(normal);
		final Vector3d unitAxis = VectorMath.tangent(unitNormal);
		this.center.set(center);
		this.radius = radius;
		this.normal.set(Coordinates3d.lower(unitNormal));
		this.axisU.set(Coordinates3d.lower(unitAxis));
		this.cachedEquation = null;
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

	@Override
	public ConicEquation equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Circle3dc.super.equation();
		}
		return this.cachedEquation;
	}
}
