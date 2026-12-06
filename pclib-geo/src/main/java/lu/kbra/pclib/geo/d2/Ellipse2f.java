package lu.kbra.pclib.geo.d2;

import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.joml.Vector3d;

import lu.kbra.pclib.geo.equation.ConicEquation;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Ellipse2f implements Ellipse2fc {

	private ConicEquation cachedEquation;
	private final Vertex2f center = new Vertex2f();
	private final Vector2f axisU = new Vector2f();
	private float radiusU;
	private float radiusV;

	public Ellipse2f(final Vector2fc center, final Vector2fc axisU, final float radiusU, final float radiusV) {
		this.set(center, axisU, radiusU, radiusV);
	}

	public Ellipse2f set(final Vector2fc center, final Vector2fc axisU, final float radiusU, final float radiusV) {
		VectorMath.requireFinite(Coordinates2f.lift(center));
		ConicEquation.validateRadius(radiusU);
		ConicEquation.validateRadius(radiusV);
		final Vector3d unitAxis = VectorMath.unit(Coordinates2f.lift(axisU));
		this.center.set(center);
		this.radiusU = radiusU;
		this.radiusV = radiusV;
		this.axisU.set(Coordinates2f.lower(unitAxis));
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2fc center() {
		return new Vertex2f(this.center);
	}

	@Override
	public Vector2fc axisU() {
		return new Vector2f(this.axisU);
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
			this.cachedEquation = Ellipse2fc.super.equation();
		}
		return this.cachedEquation;
	}
}
