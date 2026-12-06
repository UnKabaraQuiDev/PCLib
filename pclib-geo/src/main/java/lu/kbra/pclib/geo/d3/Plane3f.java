package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.equation.PlaneEquation;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Plane3f implements Plane3fc {

	private PlaneEquation cachedEquation;

	private final Vertex3f origin = new Vertex3f();
	private final Vector3f normal = new Vector3f();

	public Plane3f(final Vector3fc origin, final Vector3fc normal) {
		this.set(origin, normal);
	}

	public Plane3f set(final Vector3fc origin, final Vector3fc normal) {
		VectorMath.requireFinite(Coordinates3f.lift(origin));
		final Vector3d unitNormal = VectorMath.unit(Coordinates3f.lift(normal));
		this.origin.set(origin);
		this.normal.set(Coordinates3f.lower(unitNormal));
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3fc origin() {
		return new Vertex3f(this.origin);
	}

	@Override
	public Vector3fc normal() {
		return new Vector3f(this.normal);
	}

	@Override
	public PlaneEquation equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Plane3fc.super.equation();
		}
		return this.cachedEquation;
	}
}
