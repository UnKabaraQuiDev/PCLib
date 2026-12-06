package lu.kbra.pclib.geo.d2;

import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.joml.Vector3d;

import lu.kbra.pclib.geo.internal.Equations;

public class Ellipse2f implements Ellipse2fc {
	private final Vertex2f center = new Vertex2f();
	private final Vector2f axisU = new Vector2f();
	private float radiusU;
	private float radiusV;

	public Ellipse2f(final Vector2fc center, final Vector2fc axisU, final float radiusU, final float radiusV) {
		this.set(center, axisU, radiusU, radiusV);
	}

	public Ellipse2f set(final Vector2fc center, final Vector2fc axisU, final float radiusU, final float radiusV) {
		Equations.finite(Intersections2f.lift(center));
		Equations.radius(radiusU);
		Equations.radius(radiusV);
		final Vector3d unitAxis = Equations.unit(Intersections2f.lift(axisU));
		this.center.set(center);
		this.radiusU = radiusU;
		this.radiusV = radiusV;
		this.axisU.set(Intersections2f.lower(unitAxis));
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
}
