package lu.kbra.pclib.geo.equation;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.AffineSolver;
import lu.kbra.pclib.geo.internal.AffineSolver.Solution;
import lu.kbra.pclib.geo.internal.VectorMath;
import lu.kbra.pclib.geo.result.Result2;

public final class PlaneEquation implements ParametricEquation {

	private final Vector3dc origin;
	final Vector3dc normal;
	private final Vector3dc u;
	private final Vector3dc v;

	public PlaneEquation(final Vector3dc origin, final Vector3dc normal) {
		this.origin = VectorMath.copyFinite(origin);
		this.normal = VectorMath.unit(normal);
		this.u = VectorMath.tangent(this.normal);
		this.v = this.normal.cross(this.u, new Vector3d());
	}

	@Override
	public int dimensions() {
		return 3;
	}

	@Override
	public int parameterCount() {
		return 2;
	}

	@Override
	public double[] evaluate(final double... parameters) {
		this.checkParameterCount(parameters.length);
		return ParametricEquation.coordinates(this.at(parameters[0], parameters[1]), 3);
	}

	public Vector3d at(final double u, final double v) {
		return new Vector3d(this.origin).fma(u, this.u).fma(v, this.v);
	}

	public double cartesianValue(final Vector3dc point) {
		return (point.x() - this.origin.x()) * this.normal.x() + (point.y() - this.origin.y()) * this.normal.y()
				+ (point.z() - this.origin.z()) * this.normal.z();
	}

	/** The closest point on this plane. */
	public Vector3d project(final Vector3dc point) {
		return new Vector3d(point).fma(-this.cartesianValue(point), this.normal);
	}

	/** Orthogonal projection with the original parameter domain and scale. */
	public Result2<Vector3d, ParametricLine> project(final ParametricLine line, final double angularTolerance) {
		if (!Double.isFinite(angularTolerance) || angularTolerance < 0 || angularTolerance >= 1) {
			throw new IllegalArgumentException("Angular tolerance must be in [0, 1)");
		}
		final Vector3d projectedOrigin = this.project(line.origin);
		final Vector3d tangent = this.normal.cross(line.direction, new Vector3d()).cross(this.normal);
		if (VectorMath.length(tangent) <= angularTolerance) {
			return Result2.first(projectedOrigin);
		}
		final Vector3d displacement = tangent.mul(line.directionLength());
		if (VectorMath.length(displacement) == 0) {
			return Result2.first(projectedOrigin);
		}
		return Result2.second(new ParametricLine(projectedOrigin, displacement, line.minParameter(0), line.maxParameter(0)));
	}

	public LinearIntersection intersect(final ParametricLine line, final double epsilon) {
		final double slope = line.direction.dot(this.normal);
		final double constant = this.cartesianValue(line.origin);
		final Solution solution = AffineSolver.solve(1, epsilon, epsilon, new double[] { slope, -constant });
		switch (solution.kind()) {
		case INFINITE:
			return line.whole();
		case SINGLE:
			return line.pointAtDistance(solution.origin()[0], epsilon);
		default:
			return LinearIntersection.none();
		}
	}

	public PlaneIntersection intersect(final PlaneEquation other, final double epsilon) {
		final Solution solution = AffineSolver.solve(3,
				epsilon,
				epsilon,
				new double[] { this.normal.x(), this.normal.y(), this.normal.z(), 0 },
				new double[] { other.normal.x(), other.normal.y(), other.normal.z(), -other.cartesianValue(this.origin) });
		if (solution.kind() == AffineSolver.Kind.NONE) {
			return PlaneIntersection.NONE;
		}
		if (solution.degreesOfFreedom() != 1) {
			return PlaneIntersection.COINCIDENT;
		}
		final Vector3d originOnBoth = new Vector3d(solution.origin()).add(this.origin);
		final Vector3d direction = VectorMath.unit(new Vector3d(solution.basis()[0]));
		return PlaneIntersection.along(new ParametricLine(originOnBoth, direction, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY));
	}
}
