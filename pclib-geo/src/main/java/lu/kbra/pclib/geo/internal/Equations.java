package lu.kbra.pclib.geo.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Cartesian equations and parametric substitutions in a common three-coordinate space. */
public final class Equations {

	private Equations() {
	}

	public static Vector3d finite(final Vector3dc vector) {
		if (!vector.isFinite()) {
			throw new IllegalArgumentException("Coordinates must be finite");
		}
		return new Vector3d(vector);
	}

	public static Vector3d unit(final Vector3dc vector) {
		final Vector3d copy = finite(vector);
		final double scale = Math.max(Math.abs(copy.x), Math.max(Math.abs(copy.y), Math.abs(copy.z)));
		if (scale == 0) {
			throw new IllegalArgumentException("Direction or normal must be nonzero");
		}
		return copy.set(copy.x / scale, copy.y / scale, copy.z / scale).normalize();
	}

	public static double radius(final double radius) {
		if (!Double.isFinite(radius) || radius <= 0) {
			throw new IllegalArgumentException("Radius must be finite and positive");
		}
		return radius;
	}

	public static void direction(final Vector3dc vector) {
		finite(vector);
		if (vector.x() == 0 && vector.y() == 0 && vector.z() == 0) {
			throw new IllegalArgumentException("Direction must be nonzero");
		}
		if (!Double.isFinite(length(vector))) {
			throw new IllegalArgumentException("Direction length must be finite");
		}
	}

	private static double length(final Vector3dc vector) {
		return Math.hypot(Math.hypot(vector.x(), vector.y()), vector.z());
	}

	public static Vector3d tangent(final Vector3dc normal) {
		final Vector3d axis = Math.abs(normal.x()) < 0.8 ? new Vector3d(1, 0, 0) : new Vector3d(0, 1, 0);
		return unit(normal.cross(axis, new Vector3d()));
	}

	public static Vector3d tangent(final Vector3dc normal, final Vector3dc axis, final double epsilon) {
		final Vector3d direction = unit(axis);
		final double dot = direction.dot(normal);
		if (Math.abs(dot) > epsilon) {
			throw new IllegalArgumentException("The axis must be perpendicular to the normal");
		}
		return direction.fma(-dot, normal).normalize();
	}

	public static Vector3d offset(final Vector3dc origin, final Vector3dc point) {
		return point.sub(origin, new Vector3d());
	}

	public static double planeValue(final Vector3dc origin, final Vector3dc normal, final Vector3dc point) {
		return offset(origin, point).dot(normal);
	}

	public static double ellipseValue(final Vector3dc center, final Vector3dc u, final Vector3dc v,
			final double radiusU, final double radiusV, final Vector3dc point) {
		final Vector3d delta = offset(center, point);
		final double x = delta.dot(u) / radiusU;
		final double y = delta.dot(v) / radiusV;
		return x * x + y * y - 1;
	}

	public static final class ParametricLine {

		private final Vector3d origin;
		private final Vector3d direction;
		private final double scale;
		private final double min;
		private final double max;

		public ParametricLine(final Vector3dc origin, final Vector3dc direction, final double min, final double max) {
			this.origin = finite(origin);
			this.direction = unit(direction);
			this.scale = length(direction);
			if (!Double.isFinite(this.scale)) {
				throw new IllegalArgumentException("Direction length must be finite");
			}
			this.min = min * this.scale;
			this.max = max * this.scale;
		}

		public Vector3d at(final double parameter) {
			return new Vector3d(this.origin).fma(parameter * this.scale, this.direction);
		}

		private Vector3d atDistance(final double distance) {
			return new Vector3d(this.origin).fma(distance, this.direction);
		}

		private boolean includes(final double distance, final double epsilon) {
			return distance >= this.min - epsilon && distance <= this.max + epsilon;
		}

		public double signedDistance2D(final Vector3dc point) {
			final Vector3d delta = offset(this.origin, point);
			return this.direction.x * delta.y - this.direction.y * delta.x;
		}

		public boolean contains(final Vector3dc point, final double epsilon) {
			final Vector3d delta = offset(this.origin, point);
			final double distance = delta.dot(this.direction);
			return this.includes(distance, epsilon) && length(delta.fma(-distance, this.direction)) <= epsilon;
		}
	}

	public static final class LinearIntersection {

		public enum Kind { POINT, SEGMENT, RAY, LINE }

		public final Kind kind;
		public final Vector3dc first;
		public final Vector3dc second;

		private LinearIntersection(final Kind kind, final Vector3dc first, final Vector3dc second) {
			this.kind = kind;
			this.first = first;
			this.second = second;
		}

		public Vector3dc isolatedPoint() {
			if (this.kind != Kind.POINT) {
				throw new UnsupportedOperationException("Intersection contains a continuous interval");
			}
			return this.first;
		}
	}

	public static LinearIntersection linear(final ParametricLine a, final ParametricLine b,
			final double distanceTolerance, final double angularTolerance) {
		final Vector3d delta = offset(a.origin, b.origin);
		final Vector3d cross = a.direction.cross(b.direction, new Vector3d());
		final double square = cross.lengthSquared();
		if (square <= angularTolerance * angularTolerance) {
			final double start = delta.dot(a.direction);
			if (length(delta.fma(-start, a.direction)) > distanceTolerance) {
				return null;
			}
			final boolean forward = a.direction.dot(b.direction) >= 0;
			final double low = Math.max(a.min, start + (forward ? b.min : -b.max));
			final double high = Math.min(a.max, start + (forward ? b.max : -b.min));
			return linearInterval(a, low, high, distanceTolerance);
		}
		final double first = delta.cross(b.direction, new Vector3d()).dot(cross) / square;
		final double second = delta.cross(a.direction, new Vector3d()).dot(cross) / square;
		if (!a.includes(first, distanceTolerance) || !b.includes(second, distanceTolerance)) {
			return null;
		}
		final Vector3d point = a.atDistance(first);
		return length(offset(point, b.atDistance(second))) <= distanceTolerance
				? new LinearIntersection(LinearIntersection.Kind.POINT, point, null) : null;
	}

	private static LinearIntersection linearInterval(final ParametricLine line, final double low, final double high,
			final double epsilon) {
		if (low > high + epsilon) {
			return null;
		}
		if (low == Double.NEGATIVE_INFINITY) {
			return high == Double.POSITIVE_INFINITY
					? new LinearIntersection(LinearIntersection.Kind.LINE, line.origin, line.direction)
					: new LinearIntersection(LinearIntersection.Kind.RAY, line.atDistance(high), new Vector3d(line.direction).negate());
		}
		if (high == Double.POSITIVE_INFINITY) {
			return new LinearIntersection(LinearIntersection.Kind.RAY, line.atDistance(low), line.direction);
		}
		if (high - low <= epsilon) {
			return new LinearIntersection(LinearIntersection.Kind.POINT, line.atDistance(low + (high - low) * 0.5), null);
		}
		return new LinearIntersection(LinearIntersection.Kind.SEGMENT, line.atDistance(low), line.atDistance(high));
	}

	public static LinearIntersection linePlane(final ParametricLine line, final Vector3dc origin,
			final Vector3dc normal, final double epsilon) {
		final double constant = planeValue(origin, normal, line.origin);
		final double slope = line.direction.dot(normal);
		final MathSolver.AffineSolution solution = MathSolver.linear(1, epsilon, epsilon, new double[] { slope, -constant });
		switch (solution.kind()) {
		case INFINITE:
			return linearInterval(line, line.min, line.max, 0);
		case SINGLE:
			final double distance = solution.origin()[0];
			return line.includes(distance, epsilon)
					? new LinearIntersection(LinearIntersection.Kind.POINT, line.atDistance(distance), null) : null;
		default:
			return null;
		}
	}

	public static MathSolver.AffineSolution planeSystem(final Vector3dc firstOrigin, final Vector3dc firstNormal,
			final Vector3dc secondOrigin, final Vector3dc secondNormal, final double epsilon) {
		return MathSolver.linear(3, epsilon, epsilon,
				new double[] { firstNormal.x(), firstNormal.y(), firstNormal.z(), 0 },
				new double[] { secondNormal.x(), secondNormal.y(), secondNormal.z(),
						planeValue(firstOrigin, secondNormal, secondOrigin) });
	}

	public static ParametricLine planeLine(final Vector3dc origin, final MathSolver.AffineSolution solution) {
		return new ParametricLine(affineOrigin(origin, solution), affineDirection(solution),
				Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
	}

	public static Vector3d affineOrigin(final Vector3dc origin, final MathSolver.AffineSolution solution) {
		return new Vector3d(solution.origin()).add(origin);
	}

	public static Vector3d affineDirection(final MathSolver.AffineSolution solution) {
		return unit(new Vector3d(solution.basis()[0]));
	}

	public static List<Vector3d> lineEllipse(final ParametricLine line, final Vector3dc center, final Vector3dc u,
			final Vector3dc v, final Vector3dc normal, final double radiusU, final double radiusV,
			final double epsilon) {
		final Vector3d delta = offset(center, line.origin);
		final double slope = line.direction.dot(normal);
		final double height = delta.dot(normal);
		if (Math.abs(slope) > epsilon) {
			final double distance = -height / slope;
			if (!line.includes(distance, epsilon)) {
				return Collections.emptyList();
			}
			final Vector3d point = line.atDistance(distance);
			final double value = ellipseValue(center, u, v, radiusU, radiusV, point);
			return Math.abs(value) <= epsilon
					? Collections.singletonList(point) : Collections.emptyList();
		}
		if (Math.abs(height) > epsilon) {
			return Collections.emptyList();
		}
		final double[] roots = ellipseParameters(line, delta, u, v, radiusU, radiusV, epsilon);
		return points(line, roots, 0, 1, epsilon);
	}

	public static LinearIntersection lineDisk(final ParametricLine line, final Vector3dc center, final Vector3dc u,
			final Vector3dc v, final Vector3dc normal, final double radius, final double epsilon) {
		final Vector3d delta = offset(center, line.origin);
		final double height = delta.dot(normal);
		final double slope = line.direction.dot(normal);
		if (Math.abs(slope) > epsilon) {
			final double distance = -height / slope;
			final Vector3d point = line.atDistance(distance);
			return line.includes(distance, epsilon) && ellipseValue(center, u, v, radius, radius, point) <= epsilon
					? new LinearIntersection(LinearIntersection.Kind.POINT, point, null) : null;
		}
		if (Math.abs(height) > epsilon) {
			return null;
		}
		final double[] roots = ellipseParameters(line, delta, u, v, radius, radius, epsilon);
		return roots.length == 0 ? null
				: linearInterval(line, Math.max(line.min, roots[0]), Math.min(line.max, roots[roots.length - 1]), epsilon);
	}

	private static double[] ellipseParameters(final ParametricLine line, final Vector3dc delta, final Vector3dc u,
			final Vector3dc v, final double radiusU, final double radiusV, final double epsilon) {
		final double x = delta.dot(u) / radiusU;
		final double y = delta.dot(v) / radiusV;
		final double scale = Math.min(radiusU, radiusV);
		final double dx = line.direction.dot(u) * (scale / radiusU);
		final double dy = line.direction.dot(v) * (scale / radiusV);
		final double speed = Math.hypot(dx, dy);
		if (speed == 0) {
			throw new UnsupportedOperationException("The ellipse axes exceed the supported numeric range");
		}

		final double unitX = dx / speed;
		final double unitY = dy / speed;
		final double middle = -(x * unitX + y * unitY);
		final double distance = Math.abs(x * unitY - y * unitX);
		final double[] roots = unitCircleRoots(distance, epsilon);
		final double distancePerUnit = scale / speed;
		for (int index = 0; index < roots.length; index++) {
			roots[index] = (middle + roots[index]) * distancePerUnit;
		}
		return roots;
	}

	public static List<Vector3d> lineSphere(final ParametricLine line, final Vector3dc center, final double radius, final double epsilon) {
		final Vector3d delta = offset(center, line.origin);
		final double middle = -delta.dot(line.direction);
		final double distance = length(delta.fma(middle, line.direction)) / radius;
		return points(line, unitCircleRoots(distance, epsilon), middle, radius, epsilon);
	}

	private static double[] unitCircleRoots(final double distance, final double epsilon) {
		if (distance > 1 + epsilon) {
			return new double[0];
		}
		final double difference = distance - 1;
		return MathSolver.quadratic(1, 0,
				Math.abs(difference) <= epsilon ? 0 : difference * (distance + 1), epsilon);
	}

	private static List<Vector3d> points(final ParametricLine line, final double[] roots, final double middle,
			final double distancePerUnit, final double epsilon) {
		final List<Vector3d> result = new ArrayList<>(roots.length);
		for (final double root : roots) {
			final double distance = middle + root * distancePerUnit;
			if (line.includes(distance, epsilon)) {
				result.add(line.atDistance(distance));
			}
		}
		return result;
	}

	public static final class SectionSolution {

		public enum Kind { NONE, POINT, CIRCLE, COINCIDENT }

		public final Kind kind;
		public final Vector3dc center;
		public final Vector3dc normal;
		public final double radius;

		private SectionSolution(final Kind kind, final Vector3dc center, final Vector3dc normal, final double radius) {
			this.kind = kind;
			this.center = center;
			this.normal = normal;
			this.radius = radius;
		}

		private static SectionSolution empty(final Kind kind) {
			return new SectionSolution(kind, null, null, 0);
		}
	}

	public static SectionSolution sphereSection(final Vector3dc center, final double radius, final Vector3dc origin,
			final Vector3dc normal, final double epsilon) {
		final double height = planeValue(origin, normal, center);
		final double fraction = Math.abs(height) / radius;
		if (fraction > 1 + epsilon) {
			return SectionSolution.empty(SectionSolution.Kind.NONE);
		}
		final Vector3d projected = new Vector3d(center).fma(-height, normal);
		if (fraction >= 1 - epsilon) {
			return new SectionSolution(SectionSolution.Kind.POINT, projected, normal, 0);
		}
		final double sectionRadius = radius * Math.sqrt((1 - fraction) * (1 + fraction));
		return new SectionSolution(SectionSolution.Kind.CIRCLE, projected, normal, sectionRadius);
	}

	public static SectionSolution spherePair(final Vector3dc first, final double firstRadius, final Vector3dc second,
			final double secondRadius, final double epsilon) {
		final Vector3d axis = offset(first, second);
		final double distance = length(axis);
		final double tolerance = epsilon * Math.max(firstRadius, secondRadius);
		if (distance <= tolerance) {
			return SectionSolution.empty(Math.abs(firstRadius - secondRadius) <= tolerance
					? SectionSolution.Kind.COINCIDENT : SectionSolution.Kind.NONE);
		}
		final double along = 0.5 * (distance + (firstRadius - secondRadius) / distance * (firstRadius + secondRadius));
		final Vector3d normal = unit(axis);
		return sphereSection(first, firstRadius, new Vector3d(first).fma(along, normal), normal, epsilon);
	}
}
