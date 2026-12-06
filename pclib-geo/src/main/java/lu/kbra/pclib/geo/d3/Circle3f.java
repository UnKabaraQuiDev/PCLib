package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.equation.ConicEquation;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Circle3f implements Circle3fc {

	private ConicEquation cachedEquation;
	private final Vertex3f center = new Vertex3f();
	private final Vector3f normal = new Vector3f();
	private final Vector3f axisU = new Vector3f();
	private float radius;

	public Circle3f(final Vector3fc center, final Vector3fc normal, final float radius) {
		this.set(center, normal, radius);
	}

	public Circle3f set(final Vector3fc center, final Vector3fc normal, final float radius) {
		VectorMath.requireFinite(Coordinates3f.lift(center));
		ConicEquation.validateRadius(radius);
		final Vector3d unitNormal = VectorMath.unit(Coordinates3f.lift(normal));
		final Vector3d unitAxis = VectorMath.tangent(unitNormal);
		this.center.set(center);
		this.radius = radius;
		this.normal.set(Coordinates3f.lower(unitNormal));
		this.axisU.set(Coordinates3f.lower(unitAxis));
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3fc center() {
		return new Vertex3f(this.center);
	}

	@Override
	public Vector3fc axisU() {
		return new Vector3f(this.axisU);
	}

	@Override
	public Vector3fc normal() {
		return new Vector3f(this.normal);
	}

	@Override
	public float radius() {
		return this.radius;
	}

	@Override
	public ConicEquation equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Circle3fc.super.equation();
		}
		return this.cachedEquation;
	}
}
