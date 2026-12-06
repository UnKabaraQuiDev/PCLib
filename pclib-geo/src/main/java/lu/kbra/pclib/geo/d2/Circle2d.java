package lu.kbra.pclib.geo.d2;

import org.joml.Vector2d;
import org.joml.Vector2dc;

import lu.kbra.pclib.geo.internal.Equations;

public class Circle2d implements Circle2dc {
	private final Vertex2d center = new Vertex2d();
	private double radius;

	public Circle2d(final Vector2dc center, final double radius) {
		this.set(center, radius);
	}

	public Circle2d set(final Vector2dc center, final double radius) {
		Equations.finite(Intersections2d.lift(center));
		Equations.radius(radius);
		this.center.set(center);
		this.radius = radius;
		return this;
	}

	@Override
	public Vertex2dc center() {
		return new Vertex2d(this.center);
	}

	@Override
	public Vector2dc axisU() {
		return new Vector2d(1, 0);
	}

	@Override
	public double radius() {
		return this.radius;
	}
}
