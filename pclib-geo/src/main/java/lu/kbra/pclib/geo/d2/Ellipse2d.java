package lu.kbra.pclib.geo.d2;

import org.joml.Vector2d;
import org.joml.Vector2dc;
import org.joml.Vector3d;

import lu.kbra.pclib.geo.internal.Equations;

public class Ellipse2d implements Ellipse2dc {
	private final Vertex2d center = new Vertex2d();
	private final Vector2d axisU = new Vector2d();
	private double radiusU;
	private double radiusV;

	public Ellipse2d(final Vector2dc center, final Vector2dc axisU, final double radiusU, final double radiusV) {
		this.set(center, axisU, radiusU, radiusV);
	}

	public Ellipse2d set(final Vector2dc center, final Vector2dc axisU, final double radiusU, final double radiusV) {
		Equations.finite(Intersections2d.lift(center));
		Equations.radius(radiusU);
		Equations.radius(radiusV);
		final Vector3d unitAxis = Equations.unit(Intersections2d.lift(axisU));
		this.center.set(center);
		this.radiusU = radiusU;
		this.radiusV = radiusV;
		this.axisU.set(Intersections2d.lower(unitAxis));
		return this;
	}

	@Override
	public Vertex2dc center() {
		return new Vertex2d(this.center);
	}

	@Override
	public Vector2dc axisU() {
		return new Vector2d(this.axisU);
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
