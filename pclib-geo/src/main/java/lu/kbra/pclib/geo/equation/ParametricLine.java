package lu.kbra.pclib.geo.equation;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.VectorMath;

public final class ParametricLine implements ParametricEquation {

	final Vector3dc origin;
	final Vector3dc direction;
	private final Vector3dc displacement;
	private final int dimensions;
	private final double directionLength;
	private final double minParameter;
	private final double maxParameter;
	private final double min;
	private final double max;

	public ParametricLine(final Vector3dc origin, final Vector3dc direction, final double min, final double max) {
		this(3, origin, direction, min, max);
	}

	public ParametricLine(final int dimensions, final Vector3dc origin, final Vector3dc direction, final double min, final double max) {
		if (dimensions != 2 && dimensions != 3) {
			throw new IllegalArgumentException("Expected two or three coordinates");
		}
		if (dimensions == 2 && (origin.z() != 0 || direction.z() != 0)) {
			throw new IllegalArgumentException("A two-dimensional line must lie in the XY plane");
		}
		if (!(min <= max) || min == Double.POSITIVE_INFINITY || max == Double.NEGATIVE_INFINITY) {
			throw new IllegalArgumentException("Invalid parameter bounds");
		}
		this.dimensions = dimensions;
		this.origin = VectorMath.copyFinite(origin);
		this.displacement = VectorMath.copyFinite(direction);
		this.direction = VectorMath.unit(direction);
		this.directionLength = VectorMath.length(direction);
		if (!Double.isFinite(this.directionLength)) {
			throw new IllegalArgumentException("Direction length must be finite");
		}
		this.minParameter = min;
		this.maxParameter = max;
		this.min = min * this.directionLength;
		this.max = max * this.directionLength;
	}

	@Override
	public int dimensions() {
		return this.dimensions;
	}

	@Override
	public int parameterCount() {
		return 1;
	}

	@Override
	public double minParameter(final int index) {
		this.checkParameterIndex(index);
		return this.minParameter;
	}

	@Override
	public double maxParameter(final int index) {
		this.checkParameterIndex(index);
		return this.maxParameter;
	}

	@Override
	public double[] evaluate(final double... parameters) {
		this.checkParameterCount(parameters.length);
		return ParametricEquation.coordinates(this.at(parameters[0]), this.dimensions);
	}

	public Vector3d at(final double parameter) {
		return new Vector3d(this.origin).fma(parameter, this.displacement);
	}

	/** The displacement corresponding to a unit change in parameter. */
	public Vector3d direction() {
		return new Vector3d(this.displacement);
	}

	double directionLength() {
		return this.directionLength;
	}

	Vector3d atDistance(final double distance) {
		return new Vector3d(this.origin).fma(distance, this.direction);
	}

	boolean includes(final double distance, final double epsilon) {
		return distance >= this.min - epsilon && distance <= this.max + epsilon;
	}

	public double signedDistance2D(final Vector3dc point) {
		final Vector3d delta = point.sub(this.origin, new Vector3d());
		return this.direction.x() * delta.y - this.direction.y() * delta.x;
	}

	public boolean contains(final Vector3dc point, final double epsilon) {
		final Vector3d delta = point.sub(this.origin, new Vector3d());
		final double distance = delta.dot(this.direction);
		return this.includes(distance, epsilon) && VectorMath.length(delta.fma(-distance, this.direction)) <= epsilon;
	}

	public LinearIntersection intersect(final ParametricLine other, final double distanceTolerance, final double angularTolerance) {
		final Vector3d delta = other.origin.sub(this.origin, new Vector3d());
		final Vector3d cross = this.direction.cross(other.direction, new Vector3d());
		final double square = cross.lengthSquared();
		if (square <= angularTolerance * angularTolerance) {
			final double start = delta.dot(this.direction);
			if (VectorMath.length(delta.fma(-start, this.direction)) > distanceTolerance) {
				return LinearIntersection.none();
			}
			final boolean forward = this.direction.dot(other.direction) >= 0;
			final double low = start + (forward ? other.min : -other.max);
			final double high = start + (forward ? other.max : -other.min);
			return this.clip(low, high, distanceTolerance);
		}
		final double first = delta.cross(other.direction, new Vector3d()).dot(cross) / square;
		final double second = delta.cross(this.direction, new Vector3d()).dot(cross) / square;
		if (!this.includes(first, distanceTolerance) || !other.includes(second, distanceTolerance)) {
			return LinearIntersection.none();
		}
		final Vector3d point = this.atDistance(first);
		return VectorMath.length(other.atDistance(second).sub(point)) <= distanceTolerance ? LinearIntersection.point(point)
				: LinearIntersection.none();
	}

	LinearIntersection clip(final double minimum, final double maximum, final double epsilon) {
		final double low = Math.max(this.min, minimum);
		final double high = Math.min(this.max, maximum);
		if (low > high + epsilon) {
			return LinearIntersection.none();
		}
		if (low == Double.NEGATIVE_INFINITY) {
			return high == Double.POSITIVE_INFINITY ? LinearIntersection.line(this.origin, this.direction)
					: LinearIntersection.ray(this.atDistance(high), new Vector3d(this.direction).negate());
		}
		if (high == Double.POSITIVE_INFINITY) {
			return LinearIntersection.ray(this.atDistance(low), this.direction);
		}
		if (high - low <= epsilon) {
			return LinearIntersection.point(this.atDistance(low + (high - low) * 0.5));
		}
		return LinearIntersection.segment(this.atDistance(low), this.atDistance(high));
	}

	LinearIntersection whole() {
		return this.clip(this.min, this.max, 0);
	}

	LinearIntersection pointAtDistance(final double distance, final double epsilon) {
		return this.includes(distance, epsilon) ? LinearIntersection.point(this.atDistance(distance)) : LinearIntersection.none();
	}

	List<Vector3d> points(final double[] roots, final double middle, final double distancePerUnit, final double epsilon) {
		final List<Vector3d> result = new ArrayList<>(roots.length);
		for (final double root : roots) {
			final double distance = middle + root * distancePerUnit;
			if (this.includes(distance, epsilon)) {
				result.add(this.atDistance(distance));
			}
		}
		return result;
	}
}
