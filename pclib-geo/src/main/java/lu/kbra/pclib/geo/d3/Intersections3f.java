package lu.kbra.pclib.geo.d3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.GeometryTolerance;
import lu.kbra.pclib.geo.internal.Equations;
import lu.kbra.pclib.geo.internal.Equations.LinearIntersection;
import lu.kbra.pclib.geo.internal.Equations.CircularSection;
import lu.kbra.pclib.geo.internal.Equations.ParametricLine;

final class Intersections3f {

	static final double EPSILON = 1e-5;

	private Intersections3f() {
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

	static Optional<Circle3f> circle(final CircularSection section) {
		return section == null ? Optional.empty()
				: Optional.of(new Circle3f(lower(section.center), lower(section.normal), (float) section.radius));
	}

	static ParametricLine line(final Linear3fc curve) {
		return new ParametricLine(lift(curve.origin()), lift(curve.direction()), curve.minParameter(), curve.maxParameter());
	}

	static Optional<Shape3fc> linearIntersection(final Linear3fc first, final Linear3fc second,
			final GeometryTolerance tolerance) {
		final LinearIntersection result = Equations.linear(line(first), line(second), tolerance.distance(), tolerance.angular());
		if (result == null) {
			return Optional.empty();
		}
		final Vertex3f point = lower(result.first);
		switch (result.kind) {
		case POINT:
			return Optional.of(point);
		case SEGMENT:
			return Optional.of(new Segment3f(point, lower(result.second)));
		case RAY:
			return Optional.of(new Ray3f(point, lower(result.second)));
		case LINE:
			return Optional.of(new Line3f(point, lower(result.second)));
		default:
			throw new AssertionError(result.kind);
		}
	}

	static List<Vertex3f> between(final Shape3fc first, final Shape3fc second) {
		Objects.requireNonNull(second, "other");
		if (first instanceof Vertex3fc) {
			final Vertex3fc point = (Vertex3fc) first;
			return second.contains(point) ? Collections.singletonList(new Vertex3f(point)) : Collections.emptyList();
		}
		if (second instanceof Vertex3fc) {
			return between(second, first);
		}
		if (first instanceof Linear3fc) {
			return withLine(line((Linear3fc) first), second);
		}
		if (second instanceof Linear3fc) {
			return withLine(line((Linear3fc) second), first);
		}

		if (first instanceof Sphere3fc && second instanceof Sphere3fc) {
			final Sphere3fc a = (Sphere3fc) first;
			final Sphere3fc b = (Sphere3fc) second;
			return vertices(Equations.spheres(lift(a.center()), a.radius(), lift(b.center()), b.radius(), EPSILON));
		}
		if (first instanceof Sphere3fc && second instanceof Circle3fc) {
			return sphereCircle((Sphere3fc) first, (Circle3fc) second);
		}
		if (second instanceof Sphere3fc && first instanceof Circle3fc) {
			return sphereCircle((Sphere3fc) second, (Circle3fc) first);
		}
		if (first instanceof Conic3fc && second instanceof Conic3fc) {
			return conics((Conic3fc) first, (Conic3fc) second);
		}
		if (first instanceof Plane3fc && second instanceof Plane3fc) {
			if (((Plane3fc) first).intersectionLine((Plane3fc) second).isPresent()) {
				throw new UnsupportedOperationException("Use intersectionLine for intersecting planes");
			}
			return Collections.emptyList();
		}
		if (first instanceof Plane3fc) {
			return withPlane((Plane3fc) first, second);
		}
		if (second instanceof Plane3fc) {
			return withPlane((Plane3fc) second, first);
		}
		throw unsupported();
	}

	private static List<Vertex3f> sphereCircle(final Sphere3fc sphere, final Circle3fc circle) {
		final Vector3d center = lift(sphere.center());
		final Vector3d circleCenter = lift(circle.center());
		final Vector3d normal = lift(circle.normal());
		final CircularSection section = Equations.sphereSection(center, sphere.radius(), circleCenter, normal, EPSILON);
		if (section != null) {
			return vertices(Equations.circles(circleCenter, circle.radius(), section.center, section.radius, normal, EPSILON));
		}
		for (final Vector3d point : Equations.planeSphere(circleCenter, normal, center, sphere.radius(), EPSILON)) {
			final Vertex3f vertex = lower(point);
			if (circle.contains(vertex)) {
				return Collections.singletonList(vertex);
			}
		}
		return Collections.emptyList();
	}

	private static List<Vertex3f> withPlane(final Plane3fc plane, final Shape3fc shape) {
		if (shape instanceof Sphere3fc) {
			final Sphere3fc sphere = (Sphere3fc) shape;
			return vertices(Equations.planeSphere(lift(plane.origin()), lift(plane.normal()),
					lift(sphere.center()), sphere.radius(), EPSILON));
		}
		if (shape instanceof Conic3fc) {
			final Conic3fc conic = (Conic3fc) shape;
			final ParametricLine cut = planeCut(lift(plane.origin()), lift(plane.normal()),
					lift(conic.center()), lift(conic.normal()));
			return cut == null ? Collections.emptyList() : withLine(cut, shape);
		}
		throw unsupported();
	}

	private static List<Vertex3f> conics(final Conic3fc first, final Conic3fc second) {
		final Vector3d firstNormal = lift(first.normal());
		final Vector3d secondNormal = lift(second.normal());
		final Vector3d firstCenter = lift(first.center());
		final Vector3d secondCenter = lift(second.center());
		if (firstNormal.cross(secondNormal, new Vector3d()).lengthSquared() <= EPSILON * EPSILON) {
			if (Math.abs(Equations.planeValue(firstCenter, firstNormal, secondCenter)) > EPSILON) {
				return Collections.emptyList();
			}
			if (first instanceof Circle3fc && second instanceof Circle3fc) {
				return vertices(Equations.circles(firstCenter, first.radiusU(), secondCenter, second.radiusU(), firstNormal, EPSILON));
			}
			throw unsupported();
		}
		if (first.filled() && second.filled()) {
			throw unsupported();
		}
		final ParametricLine cut = planeCut(firstCenter, firstNormal, secondCenter, secondNormal);
		final Conic3fc boundary = first.filled() ? second : first;
		final Conic3fc other = first.filled() ? first : second;
		final List<Vertex3f> result = new ArrayList<>();
		for (final Vertex3f point : withLine(cut, boundary)) {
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

	private static List<Vertex3f> withLine(final ParametricLine line, final Shape3fc shape) {
		if (shape instanceof Linear3fc) {
			final LinearIntersection result = Equations.linear(line, line((Linear3fc) shape), EPSILON, EPSILON);
			return result == null ? Collections.emptyList() : Collections.singletonList(lower(result.isolatedPoint()));
		}
		if (shape instanceof Conic3fc) {
			final Conic3fc conic = (Conic3fc) shape;
			return vertices(Equations.lineEllipse(line, lift(conic.center()), lift(conic.axisU()), lift(conic.axisV()),
					lift(conic.normal()), conic.radiusU(), conic.radiusV(), conic.filled(), EPSILON));
		}
		if (shape instanceof Plane3fc) {
			final Plane3fc plane = (Plane3fc) shape;
			return vertices(Equations.linePlane(line, lift(plane.origin()), lift(plane.normal()), EPSILON));
		}
		if (shape instanceof Sphere3fc) {
			final Sphere3fc sphere = (Sphere3fc) shape;
			return vertices(Equations.lineSphere(line, lift(sphere.center()), sphere.radius(), EPSILON));
		}
		throw unsupported();
	}

	private static List<Vertex3f> vertices(final List<Vector3d> points) {
		final List<Vertex3f> result = new ArrayList<>(points.size());
		for (final Vector3d point : points) {
			result.add(lower(point));
		}
		return Collections.unmodifiableList(result);
	}

	private static UnsupportedOperationException unsupported() {
		return new UnsupportedOperationException("Intersection is not implemented for these primitives");
	}
}
