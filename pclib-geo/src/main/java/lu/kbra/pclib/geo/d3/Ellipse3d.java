package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.Equations;

public class Ellipse3d implements Ellipse3dc {
	private final Vertex3d center = new Vertex3d();
	private final Vector3d normal = new Vector3d();
	private final Vector3d axisU = new Vector3d();
	private double radiusU;
	private double radiusV;

	public Ellipse3d(final Vector3dc center, final Vector3dc normal, final Vector3dc axisU, final double radiusU, final double radiusV) {
		this.set(center, normal, axisU, radiusU, radiusV);
	}

	public Ellipse3d set(final Vector3dc center, final Vector3dc normal, final Vector3dc axisU, final double radiusU, final double radiusV) {
		Equations.finite(Intersections3d.lift(center));
		Equations.radius(radiusU);
		Equations.radius(radiusV);
		final Vector3d unitNormal = Equations.unit(Intersections3d.lift(normal));
		final Vector3d unitAxis = Equations.tangent(unitNormal, Intersections3d.lift(axisU), Intersections3d.EPSILON);
		this.center.set(center);
		this.radiusU = radiusU;
		this.radiusV = radiusV;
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
	public double radiusU() {
		return this.radiusU;
	}

	@Override
	public double radiusV() {
		return this.radiusV;
	}
}
