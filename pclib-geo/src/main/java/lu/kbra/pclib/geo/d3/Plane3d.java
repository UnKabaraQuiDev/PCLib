package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.equation.PlaneEquation;
import lu.kbra.pclib.geo.internal.VectorMath;

public class Plane3d implements Plane3dc {

	private PlaneEquation cachedEquation;

	private final Vertex3d origin = new Vertex3d();
	private final Vector3d normal = new Vector3d();

	public Plane3d(final Vector3dc origin, final Vector3dc normal) {
		this.set(origin, normal);
	}

	public Plane3d set(final Vector3dc origin, final Vector3dc normal) {
		VectorMath.requireFinite(origin);
		final Vector3d unitNormal = VectorMath.unit(normal);
		this.origin.set(origin);
		this.normal.set(Coordinates3d.lower(unitNormal));
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3dc origin() {
		return new Vertex3d(this.origin);
	}

	@Override
	public Vector3dc normal() {
		return new Vector3d(this.normal);
	}

	@Override
	public PlaneEquation equation() {
		if (this.cachedEquation == null) {
			this.cachedEquation = Plane3dc.super.equation();
		}
		return this.cachedEquation;
	}
}
