package lu.kbra.pclib.geo.d2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.joml.Vector2fc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.internal.Equations;
import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.internal.Equations.ParametricLine;

final class Intersections2f {

	static final double EPSILON = 1e-5;

	private Intersections2f() {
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

	static ParametricLine line(final Linear2fc curve) {
		return new ParametricLine(lift(curve.origin()), lift(curve.direction()), curve.minParameter(), curve.maxParameter());
	}

	static Optional<Shape2fc> linearIntersection(final Linear2fc first, final Linear2fc second,
			final GeometryTolerance tolerance) {
		final LinearIntersection result = Equations.linear(line(first), line(second), tolerance.distance(), tolerance.angular());
		if (result == null) {
			return Optional.empty();
		}
		final Vertex2f point = lower(result.first);
		switch (result.kind) {
		case POINT:
			return Optional.of(point);
		case SEGMENT:
			return Optional.of(new Segment2f(point, lower(result.second)));
		case RAY:
			return Optional.of(new Ray2f(point, lower(result.second)));
		case LINE:
			return Optional.of(new Line2f(point, lower(result.second)));
		default:
			throw new AssertionError(result.kind);
		}
	}

	static List<Vertex2f> between(final Shape2fc first, final Shape2fc second) {
		Objects.requireNonNull(second, "other");
		if (first instanceof Vertex2fc) {
			final Vertex2fc point = (Vertex2fc) first;
			return second.contains(point) ? Collections.singletonList(new Vertex2f(point)) : Collections.emptyList();
		}
		if (second instanceof Vertex2fc) {
			return between(second, first);
		}
		if (first instanceof Linear2fc) {
			return withLine(line((Linear2fc) first), second);
		}
		if (second instanceof Linear2fc) {
			return withLine(line((Linear2fc) second), first);
		}
		if (first instanceof Circle2fc && second instanceof Circle2fc) {
			final Circle2fc a = (Circle2fc) first;
			final Circle2fc b = (Circle2fc) second;
			return vertices(Equations.circles(lift(a.center()), a.radius(), lift(b.center()), b.radius(), new Vector3d(0, 0, 1), EPSILON));
		}
		throw unsupported();
	}

	private static List<Vertex2f> withLine(final ParametricLine line, final Shape2fc shape) {
		if (shape instanceof Linear2fc) {
			final LinearIntersection result = Equations.linear(line, line((Linear2fc) shape), EPSILON, EPSILON);
			return result == null ? Collections.emptyList() : Collections.singletonList(lower(result.isolatedPoint()));
		}
		if (shape instanceof Conic2fc) {
			final Conic2fc conic = (Conic2fc) shape;
			return vertices(Equations.lineEllipse(line, lift(conic.center()), lift(conic.axisU()), lift(conic.axisV()),
					new Vector3d(0, 0, 1), conic.radiusU(), conic.radiusV(), conic.filled(), EPSILON));
		}
		throw unsupported();
	}

	private static List<Vertex2f> vertices(final List<Vector3d> points) {
		final List<Vertex2f> result = new ArrayList<>(points.size());
		for (final Vector3d point : points) {
			result.add(lower(point));
		}
		return Collections.unmodifiableList(result);
	}

	private static UnsupportedOperationException unsupported() {
		return new UnsupportedOperationException("Intersection is not implemented for these primitives");
	}
}
