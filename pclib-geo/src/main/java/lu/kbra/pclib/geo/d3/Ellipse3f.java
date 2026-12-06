package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.internal.Equations;

public class Ellipse3f implements Ellipse3fc {
	private final Vertex3f center = new Vertex3f();
	private final Vector3f normal = new Vector3f();
	private final Vector3f axisU = new Vector3f();
	private float radiusU;
	private float radiusV;

	public Ellipse3f(final Vector3fc center, final Vector3fc normal, final Vector3fc axisU, final float radiusU, final float radiusV) {
		this.set(center, normal, axisU, radiusU, radiusV);
	}

	public Ellipse3f set(final Vector3fc center, final Vector3fc normal, final Vector3fc axisU, final float radiusU, final float radiusV) {
		Equations.finite(Intersections3f.lift(center));
		Equations.radius(radiusU);
		Equations.radius(radiusV);
		final Vector3d unitNormal = Equations.unit(Intersections3f.lift(normal));
		final Vector3d unitAxis = Equations.tangent(unitNormal, Intersections3f.lift(axisU), Intersections3f.EPSILON);
		this.center.set(center);
		this.radiusU = radiusU;
		this.radiusV = radiusV;
		this.normal.set(Intersections3f.lower(unitNormal));
		this.axisU.set(Intersections3f.lower(unitAxis));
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
}
