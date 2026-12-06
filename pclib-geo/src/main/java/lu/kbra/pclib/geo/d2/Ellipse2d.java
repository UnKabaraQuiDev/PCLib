package lu.kbra.pclib.geo.d2;

import org.joml.Vector2d;
import org.joml.Vector2dc;
import org.joml.Vector3d;

import lu.kbra.pclib.geo.equation.ConicEquation;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Ellipse2d implements Ellipse2dc {

	private ConicEquation cachedEquation;
	private final Vertex2d center = new Vertex2d();
	private final Vector2d axisU = new Vector2d();
	private double radiusU;
	private double radiusV;

	public Ellipse2d(final Vector2dc center, final Vector2dc axisU, final double radiusU, final double radiusV) {
		this.set(center, axisU, radiusU, radiusV);
	}

	public Ellipse2d set(final Vector2dc center, final Vector2dc axisU, final double radiusU, final double radiusV) {
		VectorMath.requireFinite(Coordinates2d.lift(center));
		ConicEquation.validateRadius(radiusU);
		ConicEquation.validateRadius(radiusV);
		final Vector3d unitAxis = VectorMath.unit(Coordinates2d.lift(axisU));
		this.center.set(center);
		this.radiusU = radiusU;
		this.radiusV = radiusV;
		this.axisU.set(Coordinates2d.lower(unitAxis));
		this.cachedEquation = null;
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

	@Override
	public ConicEquation equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Ellipse2dc.super.equation();
		}
		return this.cachedEquation;
	}
}
