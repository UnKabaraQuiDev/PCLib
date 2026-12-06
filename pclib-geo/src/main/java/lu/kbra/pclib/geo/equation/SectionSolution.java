package lu.kbra.pclib.geo.equation;

import org.joml.Vector3d;
import org.joml.Vector3dc;

/** A spherical section or the common set of two coincident spheres. */
public final class SectionSolution {

	public enum Kind {
		NONE,
		POINT,
		CIRCLE,
		COINCIDENT
	}

	static final SectionSolution NONE = new SectionSolution(Kind.NONE, null, null, 0);
	static final SectionSolution COINCIDENT = new SectionSolution(Kind.COINCIDENT, null, null, 0);

	private final Kind kind;
	private final Vector3d center;
	private final Vector3d normal;
	private final double radius;

	private SectionSolution(final Kind kind, final Vector3dc center, final Vector3dc normal, final double radius) {
		this.kind = kind;
		this.center = center == null ? null : new Vector3d(center);
		this.normal = normal == null ? null : new Vector3d(normal);
		this.radius = radius;
	}

	static SectionSolution point(final Vector3dc point) {
		return new SectionSolution(Kind.POINT, point, null, 0);
	}

	static SectionSolution circle(final Vector3dc center, final Vector3dc normal, final double radius) {
		return new SectionSolution(Kind.CIRCLE, center, normal, radius);
	}

	public Kind kind() {
		return this.kind;
	}

	/** The tangent point or the center of the section circle. */
	public Vector3d center() {
		if (this.center == null) {
			throw new IllegalStateException("The section has no center");
		}
		return new Vector3d(this.center);
	}

	public Vector3d normal() {
		this.requireCircle();
		return new Vector3d(this.normal);
	}

	public double radius() {
		this.requireCircle();
		return this.radius;
	}

	private void requireCircle() {
		if (this.kind != Kind.CIRCLE) {
			throw new IllegalStateException("The section is not a circle");
		}
	}
}
