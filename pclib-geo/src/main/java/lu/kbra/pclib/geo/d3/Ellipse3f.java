package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.equation.ConicEquation;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Ellipse3f implements Ellipse3fc {

	private ConicEquation cachedEquation;
	private final Vertex3f center = new Vertex3f();
	private final Vector3f normal = new Vector3f();
	private final Vector3f axisU = new Vector3f();
	private float radiusU;
	private float radiusV;

	public Ellipse3f(final Vector3fc center, final Vector3fc normal, final Vector3fc axisU, final float radiusU, final float radiusV) {
		this.set(center, normal, axisU, radiusU, radiusV);
	}

	public Ellipse3f set(final Vector3fc center, final Vector3fc normal, final Vector3fc axisU, final float radiusU, final float radiusV) {
		VectorMath.requireFinite(Coordinates3f.lift(center));
		ConicEquation.validateRadius(radiusU);
		ConicEquation.validateRadius(radiusV);
		final Vector3d unitNormal = VectorMath.unit(Coordinates3f.lift(normal));
		final Vector3d unitAxis = VectorMath.tangent(unitNormal, Coordinates3f.lift(axisU), Coordinates3f.EPSILON);
		this.center.set(center);
		this.radiusU = radiusU;
		this.radiusV = radiusV;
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
	public float radiusU() {
		return this.radiusU;
	}

	@Override
	public float radiusV() {
		return this.radiusV;
	}

	@Override
	public ConicEquation equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Ellipse3fc.super.equation();
		}
		return this.cachedEquation;
	}
}
