package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.GeometryTolerance;

final class Coordinates3f {

	static final double EPSILON = GeometryTolerance.FLOAT.distance();

	private Coordinates3f() {
	}

	static Vector3d lift(final Vector3fc point) {
		return new Vector3d(point.x(), point.y(), point.z());
	}

	static Vertex3f lower(final Vector3dc point) {
		if (!Float.isFinite((float) point.x()) || !Float.isFinite((float) point.y()) || !Float.isFinite((float) point.z())) {
			throw new UnsupportedOperationException("Intersection coordinates exceed the numeric range");
		}
		return new Vertex3f((float) point.x(), (float) point.y(), (float) point.z());
	}
}
