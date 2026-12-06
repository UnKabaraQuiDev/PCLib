package lu.kbra.pclib.geo.d2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.joml.Vector2dc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.internal.Equations;
import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.internal.Equations.ParametricLine;

final class Intersections2d {

	static final double EPSILON = 1e-10;

	private Intersections2d() {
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

	static ParametricLine line(final Linear2dc curve) {
		return new ParametricLine(lift(curve.origin()), lift(curve.direction()), curve.minParameter(), curve.maxParameter());
	}

	static Optional<Shape2dc> linearIntersection(final Linear2dc first, final Linear2dc second,
			final GeometryTolerance tolerance) {
		final LinearIntersection result = Equations.linear(line(first), line(second), tolerance.distance(), tolerance.angular());
		if (result == null) {
			return Optional.empty();
		}
		final Vertex2d point = lower(result.first);
		switch (result.kind) {
		case POINT:
			return Optional.of(point);
		case SEGMENT:
			return Optional.of(new Segment2d(point, lower(result.second)));
		case RAY:
			return Optional.of(new Ray2d(point, lower(result.second)));
		case LINE:
			return Optional.of(new Line2d(point, lower(result.second)));
		default:
			throw new AssertionError(result.kind);
		}
	}

	static List<Vertex2d> between(final Shape2dc first, final Shape2dc second) {
		Objects.requireNonNull(second, "other");
		if (first instanceof Vertex2dc) {
			final Vertex2dc point = (Vertex2dc) first;
			return second.contains(point) ? Collections.singletonList(new Vertex2d(point)) : Collections.emptyList();
		}
		if (second instanceof Vertex2dc) {
			return between(second, first);
		}
		if (first instanceof Linear2dc) {
			return withLine(line((Linear2dc) first), second);
		}
		if (second instanceof Linear2dc) {
			return withLine(line((Linear2dc) second), first);
		}
		if (first instanceof Circle2dc && second instanceof Circle2dc) {
			final Circle2dc a = (Circle2dc) first;
			final Circle2dc b = (Circle2dc) second;
			return vertices(Equations.circles(lift(a.center()), a.radius(), lift(b.center()), b.radius(), new Vector3d(0, 0, 1), EPSILON));
		}
		throw unsupported();
	}

	private static List<Vertex2d> withLine(final ParametricLine line, final Shape2dc shape) {
		if (shape instanceof Linear2dc) {
			final LinearIntersection result = Equations.linear(line, line((Linear2dc) shape), EPSILON, EPSILON);
			return result == null ? Collections.emptyList() : Collections.singletonList(lower(result.isolatedPoint()));
		}
		if (shape instanceof Conic2dc) {
			final Conic2dc conic = (Conic2dc) shape;
			return vertices(Equations.lineEllipse(line, lift(conic.center()), lift(conic.axisU()), lift(conic.axisV()),
					new Vector3d(0, 0, 1), conic.radiusU(), conic.radiusV(), conic.filled(), EPSILON));
		}
		throw unsupported();
	}

	private static List<Vertex2d> vertices(final List<Vector3d> points) {
		final List<Vertex2d> result = new ArrayList<>(points.size());
		for (final Vector3d point : points) {
			result.add(lower(point));
		}
		return Collections.unmodifiableList(result);
	}

	private static UnsupportedOperationException unsupported() {
		return new UnsupportedOperationException("Intersection is not implemented for these primitives");
	}
}
