package lu.kbra.pclib.geo.d2;

import org.joml.Vector2fc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.GeometryTolerance;

final class Coordinates2f {

	static final double EPSILON = GeometryTolerance.FLOAT.distance();

	private Coordinates2f() {
	}

	static Vector3d lift(final Vector2fc point) {
		return new Vector3d(point.x(), point.y(), 0);
	}

	static Vertex2f lower(final Vector3dc point) {
		if (!Float.isFinite((float) point.x()) || !Float.isFinite((float) point.y())) {
			throw new UnsupportedOperationException("Intersection coordinates exceed the numeric range");
		}
		return new Vertex2f((float) point.x(), (float) point.y());
	}
}
