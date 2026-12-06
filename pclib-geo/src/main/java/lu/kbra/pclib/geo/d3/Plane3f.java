package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.internal.Equations;

public class Plane3f implements Plane3fc {

	private final Vertex3f origin = new Vertex3f();
	private final Vector3f normal = new Vector3f();

	public Plane3f(final Vector3fc origin, final Vector3fc normal) {
		this.set(origin, normal);
	}

	public Plane3f set(final Vector3fc origin, final Vector3fc normal) {
		Equations.finite(Intersections3f.lift(origin));
		final Vector3d unitNormal = Equations.unit(Intersections3f.lift(normal));
		this.origin.set(origin);
		this.normal.set(Intersections3f.lower(unitNormal));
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
}
