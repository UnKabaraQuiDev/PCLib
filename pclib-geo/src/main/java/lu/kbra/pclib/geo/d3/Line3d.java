package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.Equations;

public class Line3d implements Line3dc {

	private final Vertex3d origin = new Vertex3d();
	private final Vector3d direction = new Vector3d();

	public Line3d(final Vector3dc origin, final Vector3dc direction) {
		this.set(origin, direction);
	}

	public Line3d set(final Vector3dc origin, final Vector3dc direction) {
		final Vector3d displacement = new Vector3d(direction);
		Equations.finite(Intersections3d.lift(origin));
		Equations.direction(Intersections3d.lift(displacement));
		this.origin.set(origin);
		this.direction.set(displacement);
		return this;
	}

	@Override
	public Vertex3dc origin() {
		return new Vertex3d(this.origin);
	}

	@Override
	public Vector3dc direction() {
		return new Vector3d(this.direction);
	}

	@Override
	public double minParameter() {
		return Double.NEGATIVE_INFINITY;
	}

	@Override
	public double maxParameter() {
		return Double.POSITIVE_INFINITY;
	}
}
