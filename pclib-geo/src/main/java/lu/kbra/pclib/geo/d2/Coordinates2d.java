package lu.kbra.pclib.geo.d2;

import org.joml.Vector2dc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.GeometryTolerance;

final class Coordinates2d {

	static final double EPSILON = GeometryTolerance.DOUBLE.distance();

	private Coordinates2d() {
	}

	static Vector3d lift(final Vector2dc point) {
		return new Vector3d(point.x(), point.y(), 0);
	}

	static Vertex2d lower(final Vector3dc point) {
		if (!point.isFinite()) {
			throw new UnsupportedOperationException("Intersection coordinates exceed the numeric range");
		}
		return new Vertex2d(point.x(), point.y());
	}
}
