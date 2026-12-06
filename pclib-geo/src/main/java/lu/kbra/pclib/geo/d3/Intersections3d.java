package lu.kbra.pclib.geo.d3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.internal.Equations;
import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.internal.Equations.CircularSection;
import lu.kbra.pclib.geo.internal.Equations.ParametricLine;

final class Intersections3d {

	static final double EPSILON = 1e-10;

	private Intersections3d() {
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

	static Optional<Circle3d> circle(final CircularSection section) {
		return section == null ? Optional.empty()
				: Optional.of(new Circle3d(lower(section.center), lower(section.normal), section.radius));
	}

	static ParametricLine line(final Linear3dc curve) {
		return new ParametricLine(lift(curve.origin()), lift(curve.direction()), curve.minParameter(), curve.maxParameter());
	}

	static Optional<Shape3dc> linearIntersection(final Linear3dc first, final Linear3dc second,
			final GeometryTolerance tolerance) {
		final LinearIntersection result = Equations.linear(line(first), line(second), tolerance.distance(), tolerance.angular());
		if (result == null) {
			return Optional.empty();
		}
		final Vertex3d point = lower(result.first);
		switch (result.kind) {
		case POINT:
			return Optional.of(point);
		case SEGMENT:
			return Optional.of(new Segment3d(point, lower(result.second)));
		case RAY:
			return Optional.of(new Ray3d(point, lower(result.second)));
		case LINE:
			return Optional.of(new Line3d(point, lower(result.second)));
		default:
			throw new AssertionError(result.kind);
		}
	}

	static List<Vertex3d> between(final Shape3dc first, final Shape3dc second) {
		Objects.requireNonNull(second, "other");
		if (first instanceof Vertex3dc) {
			final Vertex3dc point = (Vertex3dc) first;
			return second.contains(point) ? Collections.singletonList(new Vertex3d(point)) : Collections.emptyList();
		}
		if (second instanceof Vertex3dc) {
			return between(second, first);
		}
		if (first instanceof Linear3dc) {
			return withLine(line((Linear3dc) first), second);
		}
		if (second instanceof Linear3dc) {
			return withLine(line((Linear3dc) second), first);
		}

		if (first instanceof Sphere3dc && second instanceof Sphere3dc) {
			final Sphere3dc a = (Sphere3dc) first;
			final Sphere3dc b = (Sphere3dc) second;
			return vertices(Equations.spheres(lift(a.center()), a.radius(), lift(b.center()), b.radius(), EPSILON));
		}
		if (first instanceof Sphere3dc && second instanceof Circle3dc) {
			return sphereCircle((Sphere3dc) first, (Circle3dc) second);
		}
		if (second instanceof Sphere3dc && first instanceof Circle3dc) {
			return sphereCircle((Sphere3dc) second, (Circle3dc) first);
		}
		if (first instanceof Conic3dc && second instanceof Conic3dc) {
			return conics((Conic3dc) first, (Conic3dc) second);
		}
		if (first instanceof Plane3dc && second instanceof Plane3dc) {
			if (((Plane3dc) first).intersectionLine((Plane3dc) second).isPresent()) {
				throw new UnsupportedOperationException("Use intersectionLine for intersecting planes");
			}
			return Collections.emptyList();
		}
		if (first instanceof Plane3dc) {
			return withPlane((Plane3dc) first, second);
		}
		if (second instanceof Plane3dc) {
			return withPlane((Plane3dc) second, first);
		}
		throw unsupported();
	}

	private static List<Vertex3d> sphereCircle(final Sphere3dc sphere, final Circle3dc circle) {
		final Vector3d center = lift(sphere.center());
		final Vector3d circleCenter = lift(circle.center());
		final Vector3d normal = lift(circle.normal());
		final CircularSection section = Equations.sphereSection(center, sphere.radius(), circleCenter, normal, EPSILON);
		if (section != null) {
			return vertices(Equations.circles(circleCenter, circle.radius(), section.center, section.radius, normal, EPSILON));
		}
		for (final Vector3d point : Equations.planeSphere(circleCenter, normal, center, sphere.radius(), EPSILON)) {
			final Vertex3d vertex = lower(point);
			if (circle.contains(vertex)) {
				return Collections.singletonList(vertex);
			}
		}
		return Collections.emptyList();
	}

	private static List<Vertex3d> withPlane(final Plane3dc plane, final Shape3dc shape) {
		if (shape instanceof Sphere3dc) {
			final Sphere3dc sphere = (Sphere3dc) shape;
			return vertices(Equations.planeSphere(lift(plane.origin()), lift(plane.normal()),
					lift(sphere.center()), sphere.radius(), EPSILON));
		}
		if (shape instanceof Conic3dc) {
			final Conic3dc conic = (Conic3dc) shape;
			final ParametricLine cut = planeCut(lift(plane.origin()), lift(plane.normal()),
					lift(conic.center()), lift(conic.normal()));
			return cut == null ? Collections.emptyList() : withLine(cut, shape);
		}
		throw unsupported();
	}

	private static List<Vertex3d> conics(final Conic3dc first, final Conic3dc second) {
		final Vector3d firstNormal = lift(first.normal());
		final Vector3d secondNormal = lift(second.normal());
		final Vector3d firstCenter = lift(first.center());
		final Vector3d secondCenter = lift(second.center());
		if (firstNormal.cross(secondNormal, new Vector3d()).lengthSquared() <= EPSILON * EPSILON) {
			if (Math.abs(Equations.planeValue(firstCenter, firstNormal, secondCenter)) > EPSILON) {
				return Collections.emptyList();
			}
			if (first instanceof Circle3dc && second instanceof Circle3dc) {
				return vertices(Equations.circles(firstCenter, first.radiusU(), secondCenter, second.radiusU(), firstNormal, EPSILON));
			}
			throw unsupported();
		}
		if (first.filled() && second.filled()) {
			throw unsupported();
		}
		final ParametricLine cut = planeCut(firstCenter, firstNormal, secondCenter, secondNormal);
		final Conic3dc boundary = first.filled() ? second : first;
		final Conic3dc other = first.filled() ? first : second;
		final List<Vertex3d> result = new ArrayList<>();
		for (final Vertex3d point : withLine(cut, boundary)) {
			if (other.contains(point)) {
				result.add(point);
			}
		}
		return Collections.unmodifiableList(result);
	}

	private static ParametricLine planeCut(final Vector3dc firstOrigin, final Vector3dc firstNormal,
			final Vector3dc secondOrigin, final Vector3dc secondNormal) {
		final Vector3d[] line = Equations.planeLine(firstOrigin, firstNormal, secondOrigin, secondNormal, EPSILON);
		return line.length == 0 ? null : new ParametricLine(line[0], line[1], Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
	}

	private static List<Vertex3d> withLine(final ParametricLine line, final Shape3dc shape) {
		if (shape instanceof Linear3dc) {
			final LinearIntersection result = Equations.linear(line, line((Linear3dc) shape), EPSILON, EPSILON);
			return result == null ? Collections.emptyList() : Collections.singletonList(lower(result.isolatedPoint()));
		}
		if (shape instanceof Conic3dc) {
			final Conic3dc conic = (Conic3dc) shape;
			return vertices(Equations.lineEllipse(line, lift(conic.center()), lift(conic.axisU()), lift(conic.axisV()),
					lift(conic.normal()), conic.radiusU(), conic.radiusV(), conic.filled(), EPSILON));
		}
		if (shape instanceof Plane3dc) {
			final Plane3dc plane = (Plane3dc) shape;
			return vertices(Equations.linePlane(line, lift(plane.origin()), lift(plane.normal()), EPSILON));
		}
		if (shape instanceof Sphere3dc) {
			final Sphere3dc sphere = (Sphere3dc) shape;
			return vertices(Equations.lineSphere(line, lift(sphere.center()), sphere.radius(), EPSILON));
		}
		throw unsupported();
	}

	private static List<Vertex3d> vertices(final List<Vector3d> points) {
		final List<Vertex3d> result = new ArrayList<>(points.size());
		for (final Vector3d point : points) {
			result.add(lower(point));
		}
		return Collections.unmodifiableList(result);
	}

	private static UnsupportedOperationException unsupported() {
		return new UnsupportedOperationException("Intersection is not implemented for these primitives");
	}
}
