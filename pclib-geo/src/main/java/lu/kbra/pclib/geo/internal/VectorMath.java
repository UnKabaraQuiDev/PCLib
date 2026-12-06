package lu.kbra.pclib.geo.internal;

import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Validation and basic operations for Cartesian vectors. */
public final class VectorMath {

	private VectorMath() {
	}

	public static void requireFinite(final Vector3dc vector) {
		if (!vector.isFinite()) {
			throw new IllegalArgumentException("Coordinates must be finite");
		}
	}

	public static Vector3d copyFinite(final Vector3dc vector) {
		VectorMath.requireFinite(vector);
		return new Vector3d(vector);
	}

	public static Vector3d unit(final Vector3dc vector) {
		final Vector3d copy = VectorMath.copyFinite(vector);
		final double scale = Math.max(Math.abs(copy.x), Math.max(Math.abs(copy.y), Math.abs(copy.z)));
		if (scale == 0) {
			throw new IllegalArgumentException("Direction or normal must be nonzero");
		}
		return copy.set(copy.x / scale, copy.y / scale, copy.z / scale).normalize();
	}

	public static void direction(final Vector3dc vector) {
		VectorMath.requireFinite(vector);
		if (vector.x() == 0 && vector.y() == 0 && vector.z() == 0) {
			throw new IllegalArgumentException("Direction must be nonzero");
		}
		if (!Double.isFinite(VectorMath.length(vector))) {
			throw new IllegalArgumentException("Direction length must be finite");
		}
	}

	public static double length(final Vector3dc vector) {
		return Math.hypot(Math.hypot(vector.x(), vector.y()), vector.z());
	}

	public static Vector3d tangent(final Vector3dc normal) {
		final Vector3d axis = Math.abs(normal.x()) < 0.8 ? new Vector3d(1, 0, 0) : new Vector3d(0, 1, 0);
		return VectorMath.unit(normal.cross(axis, new Vector3d()));
	}

	public static Vector3d tangent(final Vector3dc normal, final Vector3dc axis, final double epsilon) {
		final Vector3d direction = VectorMath.unit(axis);
		final double dot = direction.dot(normal);
		if (Math.abs(dot) > epsilon) {
			throw new IllegalArgumentException("The axis must be perpendicular to the normal");
		}
		return direction.fma(-dot, normal).normalize();
	}
}
