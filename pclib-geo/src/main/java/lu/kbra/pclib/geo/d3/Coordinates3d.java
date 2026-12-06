package lu.kbra.pclib.geo.d3;

import org.joml.Vector3dc;

import lu.kbra.pclib.geo.GeometryTolerance;

final class Coordinates3d {

	static final double EPSILON = GeometryTolerance.DOUBLE.distance();

	private Coordinates3d() {
	}

	static Vertex3d lower(final Vector3dc point) {
		if (!point.isFinite()) {
			throw new UnsupportedOperationException("Intersection coordinates exceed the numeric range");
		}
		return new Vertex3d(point.x(), point.y(), point.z());
	}
}
