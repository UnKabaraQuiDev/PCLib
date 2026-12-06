package lu.kbra.pclib.geo.equation;

import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Zero or more solutions on a single supporting line. */
public final class LinearIntersection {

	public enum Kind {
		NONE,
		POINT,
		SEGMENT,
		RAY,
		LINE
	}

	private static final LinearIntersection EMPTY = new LinearIntersection(Kind.NONE, null, null);

	private final Kind kind;
	private final Vector3d origin;
	private final Vector3d extent;

	private LinearIntersection(final Kind kind, final Vector3dc origin, final Vector3dc extent) {
		this.kind = kind;
		this.origin = origin == null ? null : new Vector3d(origin);
		this.extent = extent == null ? null : new Vector3d(extent);
	}

	static LinearIntersection none() {
		return LinearIntersection.EMPTY;
	}

	static LinearIntersection point(final Vector3dc point) {
		return new LinearIntersection(Kind.POINT, point, null);
	}

	static LinearIntersection segment(final Vector3dc start, final Vector3dc end) {
		return new LinearIntersection(Kind.SEGMENT, start, end);
	}

	static LinearIntersection ray(final Vector3dc origin, final Vector3dc direction) {
		return new LinearIntersection(Kind.RAY, origin, direction);
	}

	static LinearIntersection line(final Vector3dc origin, final Vector3dc direction) {
		return new LinearIntersection(Kind.LINE, origin, direction);
	}

	public Kind kind() {
		return this.kind;
	}

	/** The isolated point, the segment start, or the line or ray origin. */
	public Vector3d origin() {
		if (this.kind == Kind.NONE) {
			throw new IllegalStateException("An empty intersection has no origin");
		}
		return new Vector3d(this.origin);
	}

	public Vector3d end() {
		if (this.kind != Kind.SEGMENT) {
			throw new IllegalStateException("Only a segment has an end");
		}
		return new Vector3d(this.extent);
	}

	public Vector3d direction() {
		if (this.kind != Kind.LINE && this.kind != Kind.RAY) {
			throw new IllegalStateException("Only a line or ray has a direction");
		}
		return new Vector3d(this.extent);
	}
}
