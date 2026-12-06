package lu.kbra.pclib.geo.equation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.PolynomialSolver;
import lu.kbra.pclib.geo.internal.VectorMath;

/** A planar normalized quadratic and its trigonometric parameterization. */
public final class ConicEquation implements ParametricEquation {

	private final Vector3dc center;
	private final Vector3dc normal;
	private final Vector3dc u;
	private final Vector3dc v;
	private final double radiusU;
	private final double radiusV;

	private final boolean filled;
	private final int dimensions;
	private final PlaneEquation plane;

	public ConicEquation(
			final int dimensions,
			final boolean filled,
			final Vector3dc center,
			final Vector3dc normal,
			final Vector3dc u,
			final double radiusU,
			final double radiusV) {
		if (dimensions != 2 && dimensions != 3) {
			throw new IllegalArgumentException("Expected two or three coordinates");
		}
		if (dimensions == 2 && (center.z() != 0 || u.z() != 0 || normal.x() != 0 || normal.y() != 0)) {
			throw new IllegalArgumentException("A two-dimensional conic must lie in the XY plane");
		}
		this.dimensions = dimensions;
		this.filled = filled;
		this.center = VectorMath.copyFinite(center);
		this.plane = new PlaneEquation(this.center, normal);
		this.normal = this.plane.normal;
		this.u = VectorMath.unit(new Vector3d(u).fma(-u.dot(this.normal), this.normal));
		this.v = this.normal.cross(this.u, new Vector3d());
		this.radiusU = ConicEquation.validateRadius(radiusU);
		this.radiusV = ConicEquation.validateRadius(radiusV);
	}

	public PlaneEquation plane() {
		return this.plane;
	}

	public static double validateRadius(final double radius) {
		if (!Double.isFinite(radius) || radius <= 0) {
			throw new IllegalArgumentException("Radius must be finite and positive");
		}
		return radius;
	}

	@Override
	public int dimensions() {
		return this.dimensions;
	}

	@Override
	public int parameterCount() {
		return this.filled ? 2 : 1;
	}

	@Override
	public double minParameter(final int index) {
		this.checkParameterIndex(index);
		return 0;
	}

	@Override
	public double maxParameter(final int index) {
		this.checkParameterIndex(index);
		return index == 0 ? 2 * Math.PI : 1;
	}

	@Override
	public double[] evaluate(final double... parameters) {
		this.checkParameterCount(parameters.length);
		final double angle = parameters[0];
		final double radial = this.filled ? parameters[1] : 1;
		if (this.filled && !(radial >= 0 && radial <= 1)) {
			throw new IllegalArgumentException("Radial parameter must be in [0, 1]");
		}
		return ParametricEquation.coordinates(this.at(radial * Math.cos(angle), radial * Math.sin(angle)), this.dimensions);
	}

	public double cartesianValue(final Vector3dc point) {
		final Vector3d delta = point.sub(this.center, new Vector3d());
		final double x = delta.dot(this.u) / this.radiusU;
		final double y = delta.dot(this.v) / this.radiusV;
		return x * x + y * y - 1;
	}

	public boolean contains(final Vector3dc point, final double epsilon) {
		return this.contains(point, this.filled, epsilon);
	}

	/** Intersects the line with the boundary of this conic. */
	public List<Vector3d> intersect(final ParametricLine line, final double epsilon) {
		final Vector3d delta = line.origin.sub(this.center, new Vector3d());
		final double slope = line.direction.dot(this.normal);
		final double height = delta.dot(this.normal);
		if (Math.abs(slope) > epsilon) {
			final double distance = -height / slope;
			if (!line.includes(distance, epsilon)) {
				return Collections.emptyList();
			}
			final Vector3d point = line.atDistance(distance);
			final double value = this.cartesianValue(point);
			return Math.abs(value) <= epsilon ? Collections.singletonList(point) : Collections.emptyList();
		}
		if (Math.abs(height) > epsilon) {
			return Collections.emptyList();
		}
		final double[] roots = this.ellipseParameters(line, delta, epsilon);
		return line.points(roots, 0, 1, epsilon);
	}

	/** Clips the parameter domain of the line to this filled conic. */
	public LinearIntersection clipLine(final ParametricLine line, final double epsilon) {
		if (!this.filled) {
			throw new IllegalStateException("Clipping requires a filled conic");
		}
		final Vector3d delta = line.origin.sub(this.center, new Vector3d());
		final double height = delta.dot(this.normal);
		final double slope = line.direction.dot(this.normal);
		if (Math.abs(slope) > epsilon) {
			final double distance = -height / slope;
			final Vector3d point = line.atDistance(distance);
			return line.includes(distance, epsilon) && this.cartesianValue(point) <= epsilon ? LinearIntersection.point(point)
					: LinearIntersection.none();
		}
		if (Math.abs(height) > epsilon) {
			return LinearIntersection.none();
		}
		final double[] roots = this.ellipseParameters(line, delta, epsilon);
		return roots.length == 0 ? LinearIntersection.none() : line.clip(roots[0], roots[roots.length - 1], epsilon);
	}

	private double[] ellipseParameters(final ParametricLine line, final Vector3dc delta, final double epsilon) {
		final double x = delta.dot(this.u) / this.radiusU;
		final double y = delta.dot(this.v) / this.radiusV;
		final double scale = Math.min(this.radiusU, this.radiusV);
		final double dx = line.direction.dot(this.u) * (scale / this.radiusU);
		final double dy = line.direction.dot(this.v) * (scale / this.radiusV);
		final double speed = Math.hypot(dx, dy);
		if (speed == 0) {
			throw new UnsupportedOperationException("The ellipse axes exceed the supported numeric range");
		}

		final double unitX = dx / speed;
		final double unitY = dy / speed;
		final double middle = -(x * unitX + y * unitY);
		final double distance = Math.abs(x * unitY - y * unitX);
		final double[] roots = PolynomialSolver.unitCircleRoots(distance, epsilon);
		final double distancePerUnit = scale / speed;
		for (int index = 0; index < roots.length; index++) {
			roots[index] = (middle + roots[index]) * distancePerUnit;
		}
		return roots;
	}

	private boolean contains(final Vector3dc point, final boolean filled, final double epsilon) {
		if (Math.abs(this.plane.cartesianValue(point)) > epsilon) {
			return false;
		}
		final double value = this.cartesianValue(point);
		return filled ? value <= epsilon : Math.abs(value) <= epsilon;
	}

	public ConicIntersection intersect(final ConicEquation other, final double epsilon) {
		final PlaneIntersection planes = this.plane.intersect(other.plane, epsilon);
		final List<Vector3d> points = new ArrayList<>();
		if (planes.kind() == PlaneIntersection.Kind.NONE) {
			return new ConicIntersection(false, points);
		}
		if (planes.kind() == PlaneIntersection.Kind.COINCIDENT) {
			return this.coplanarBoundary(other, epsilon);
		}
		for (final Vector3d point : this.intersect(planes.line(), epsilon)) {
			if (other.contains(point, false, epsilon)) {
				points.add(point);
			}
		}
		return new ConicIntersection(false, points);
	}

	public List<Vector3d> intersectDisk(final ConicEquation disk, final double epsilon) {
		if (!disk.filled) {
			throw new IllegalArgumentException("Expected a filled conic");
		}
		final PlaneIntersection planes = this.plane.intersect(disk.plane, epsilon);
		final List<Vector3d> points = new ArrayList<>();
		if (planes.kind() == PlaneIntersection.Kind.NONE) {
			return points;
		}
		if (planes.kind() == PlaneIntersection.Kind.COINCIDENT) {
			throw new UnsupportedOperationException("Coplanar boundary–disk intersections can contain arcs");
		}
		for (final Vector3d point : this.intersect(planes.line(), epsilon)) {
			if (disk.contains(point, true, epsilon)) {
				points.add(point);
			}
		}
		return points;
	}

	private ConicIntersection coplanarBoundary(final ConicEquation other, final double epsilon) {
		final double[] polynomial = this.halfAnglePolynomial(other);
		double largest = 0;
		for (final double coefficient : polynomial) {
			if (!Double.isFinite(coefficient)) {
				throw new UnsupportedOperationException("Conic intersection coefficients exceed the numeric range");
			}
			largest = Math.max(largest, Math.abs(coefficient));
		}
		if (largest <= epsilon) {
			return new ConicIntersection(true, Collections.emptyList());
		}

		// t = tan(angle/2) covers the right half for |t| <= 1. Its reciprocal covers the left half.
		final double rootTolerance = Math.max(32 * Math.ulp(1.0), epsilon * epsilon);
		final List<Vector3d> points = new ArrayList<>();
		for (final double t : PolynomialSolver.solveBetween(-1, 1, rootTolerance, polynomial).values()) {
			points.add(this.atHalfAngle(t, false));
		}
		final double[] reciprocal = { polynomial[4], polynomial[3], polynomial[2], polynomial[1], polynomial[0] };
		for (final double t : PolynomialSolver.solveBetween(-1, 1, rootTolerance, reciprocal).values()) {
			if (Math.abs(t) < 1) {
				points.add(this.atHalfAngle(t, true));
			}
		}
		return new ConicIntersection(false, points);
	}

	private double[] halfAnglePolynomial(final ConicEquation other) {
		final Vector3d delta = this.center.sub(other.center, new Vector3d());
		final double[] x = this.substitute(delta, other.u, other.radiusU);
		final double[] y = this.substitute(delta, other.v, other.radiusV);
		final double[] coefficients = { -1, 0, -2, 0, -1 };
		for (int i = 0; i < x.length; i++) {
			for (int j = 0; j < x.length; j++) {
				coefficients[i + j] += x[i] * x[j] + y[i] * y[j];
			}
		}
		return coefficients;
	}

	private Vector3d atHalfAngle(final double parameter, final boolean reciprocal) {
		final double square = parameter * parameter;
		final double denominator = 1 + square;
		final double cosine = (1 - square) / denominator;
		return this.at(reciprocal ? -cosine : cosine, 2 * parameter / denominator);
	}

	private double[] substitute(final Vector3dc delta, final Vector3dc axis, final double radius) {
		final double constant = delta.dot(axis) / radius;
		final double cosine = this.u.dot(axis) * (this.radiusU / radius);
		final double sine = this.v.dot(axis) * (this.radiusV / radius);
		return new double[] { constant + cosine, 2 * sine, constant - cosine };
	}

	private Vector3d at(final double cosine, final double sine) {
		return new Vector3d(this.center).fma(this.radiusU * cosine, this.u).fma(this.radiusV * sine, this.v);
	}
}
