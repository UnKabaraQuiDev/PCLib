package lu.kbra.pclib.geo.d3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.ConicEquation;
import lu.kbra.pclib.geo.internal.Equations.ParametricLine;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

final class Coordinates3d {

	static final double EPSILON = 1e-10;

	private Coordinates3d() {
	}

	static Vector3d lift(final Vector3dc point) {
		return new Vector3d(point.x(), point.y(), point.z());
	}

	static Vertex3d lower(final Vector3dc point) {
		if (!point.isFinite()) {
			throw new UnsupportedOperationException("Intersection coordinates exceed the numeric range");
		}
		return new Vertex3d(point.x(), point.y(), point.z());
	}

	static ParametricLine line(final Linear3dc curve) {
		return new ParametricLine(lift(curve.origin()), lift(curve.direction()), curve.minParameter(), curve.maxParameter());
	}

	static ConicEquation conic(final Conic3dc conic) {
		return new ConicEquation(lift(conic.center()), lift(conic.normal()), lift(conic.axisU()), conic.radiusU(), conic.radiusV());
	}

	static List<Vertex3d> vertices(final List<Vector3d> points) {
		final List<Vertex3d> result = new ArrayList<>(points.size());
		for (final Vector3d point : points) {
			result.add(lower(point));
		}
		return Collections.unmodifiableList(result);
	}

	static Result3<None, Vertex3d, List<Vertex3d>> finite(final List<Vector3d> points) {
		if (points.isEmpty()) {
			return Result3.first(None.INSTANCE);
		}
		return points.size() == 1 ? Result3.second(lower(points.get(0))) : Result3.third(vertices(points));
	}
}
