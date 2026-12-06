package lu.kbra.pclib.geo.internal;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.Equations.ParametricLine;
import lu.kbra.pclib.geo.internal.MathSolver.AffineSolution;
import lu.kbra.pclib.geo.internal.MathSolver.Roots;

/** A planar normalized quadratic and its trigonometric parameterization. */
public final class ConicEquation {

	public final Vector3dc center;
	public final Vector3dc normal;
	private final Vector3dc u;
	private final Vector3dc v;
	private final double radiusU;
	private final double radiusV;

	public ConicEquation(final Vector3dc center, final Vector3dc normal, final Vector3dc u,
			final double radiusU, final double radiusV) {
		this.center = center;
		this.normal = Equations.unit(normal);
		this.u = Equations.unit(new Vector3d(u).fma(-u.dot(this.normal), this.normal));
		this.v = this.normal.cross(this.u, new Vector3d());
		this.radiusU = radiusU;
		this.radiusV = radiusV;
	}

	public static ConicEquation circle(final Vector3dc center, final Vector3dc normal, final double radius) {
		return new ConicEquation(center, normal, Equations.tangent(normal), radius, radius);
	}

	public List<Vector3d> withLine(final ParametricLine line, final double epsilon) {
		return Equations.lineEllipse(line, this.center, this.u, this.v, this.normal, this.radiusU, this.radiusV, epsilon);
	}

	public Equations.LinearIntersection diskWithLine(final ParametricLine line, final double epsilon) {
		return Equations.lineDisk(line, this.center, this.u, this.v, this.normal, this.radiusU, epsilon);
	}

	public boolean contains(final Vector3dc point, final boolean filled, final double epsilon) {
		if (Math.abs(Equations.planeValue(this.center, this.normal, point)) > epsilon) {
			return false;
		}
		final double value = Equations.ellipseValue(this.center, this.u, this.v, this.radiusU, this.radiusV, point);
		return filled ? value <= epsilon : Math.abs(value) <= epsilon;
	}

	public static final class Solution {
		public final boolean coincident;
		public final List<Vector3d> points;

		private Solution(final boolean coincident, final List<Vector3d> points) {
			this.coincident = coincident;
			this.points = points;
		}
	}

	public Solution withBoundary(final ConicEquation other, final double epsilon) {
		final AffineSolution planes = Equations.planeSystem(this.center, this.normal, other.center, other.normal, epsilon);
		final List<Vector3d> points = new ArrayList<>();
		if (planes.kind() == MathSolver.Kind.NONE) {
			return new Solution(false, points);
		}
		if (planes.degreesOfFreedom() != 1) {
			return this.coplanarBoundary(other, epsilon);
		}
		for (final Vector3d point : this.withLine(Equations.planeLine(this.center, planes), epsilon)) {
			if (other.contains(point, false, epsilon)) {
				points.add(point);
			}
		}
		return new Solution(false, points);
	}

	public List<Vector3d> withDisk(final ConicEquation disk, final double epsilon) {
		final AffineSolution planes = Equations.planeSystem(this.center, this.normal, disk.center, disk.normal, epsilon);
		final List<Vector3d> points = new ArrayList<>();
		if (planes.kind() == MathSolver.Kind.NONE) {
			return points;
		}
		if (planes.degreesOfFreedom() != 1) {
			throw new UnsupportedOperationException("Coplanar boundary–disk intersections can contain arcs");
		}
		for (final Vector3d point : this.withLine(Equations.planeLine(this.center, planes), epsilon)) {
			if (disk.contains(point, true, epsilon)) {
				points.add(point);
			}
		}
		return points;
	}

	private Solution coplanarBoundary(final ConicEquation other, final double epsilon) {
		final Vector3d delta = Equations.offset(other.center, this.center);
		final double[] x = this.substitute(delta, other.u, other.radiusU);
		final double[] y = this.substitute(delta, other.v, other.radiusV);
		final double[] polynomial = { -1, 0, -2, 0, -1 };
		for (int i = 0; i < x.length; i++) {
			for (int j = 0; j < x.length; j++) {
				polynomial[i + j] += x[i] * x[j] + y[i] * y[j];
			}
		}

		// The half-angle substitution sends angle pi to infinity; test that point separately.
		final boolean atInfinity = Math.abs(polynomial[4]) <= epsilon;
		double largest = 0;
		for (final double coefficient : polynomial) {
			largest = Math.max(largest, Math.abs(coefficient));
		}
		final List<Vector3d> points = new ArrayList<>();
		if (largest <= epsilon) {
			return new Solution(true, points);
		}
		if (atInfinity) {
			polynomial[4] = 0;
		}
		final Roots roots = MathSolver.polynomial(Math.max(32 * Math.ulp(1.0), epsilon * epsilon), polynomial);

		for (final double t : roots.values()) {
			final double angle = 2 * Math.atan(t);
			points.add(this.at(Math.cos(angle), Math.sin(angle)));
		}
		if (atInfinity) {
			points.add(this.at(-1, 0));
		}
		return new Solution(false, points);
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
