package lu.kbra.pclib.geo.equation;

import java.util.Collections;
import java.util.List;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.internal.PolynomialSolver;
import lu.kbra.pclib.geo.internal.VectorMath;

public final class SphereEquation implements ParametricEquation {

	private final Vector3dc center;
	private final double radius;

	public SphereEquation(final Vector3dc center, final double radius) {
		this.center = VectorMath.copyFinite(center);
		this.radius = SphereEquation.validateRadius(radius);
	}

	public static double validateRadius(final double radius) {
		if (!Double.isFinite(radius) || radius <= 0) {
			throw new IllegalArgumentException("Radius must be finite and positive");
		}
		return radius;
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
	public double minParameter(final int index) {
		this.checkParameterIndex(index);
		return index == 0 ? 0 : -Math.PI / 2;
	}

	@Override
	public double maxParameter(final int index) {
		this.checkParameterIndex(index);
		return index == 0 ? 2 * Math.PI : Math.PI / 2;
	}

	@Override
	public double[] evaluate(final double... parameters) {
		this.checkParameterCount(parameters.length);
		return ParametricEquation.coordinates(this.at(parameters[0], parameters[1]), 3);
	}

	public Vector3d at(final double azimuth, final double elevation) {
		final double radial = this.radius * Math.cos(elevation);
		return new Vector3d(this.center).add(radial * Math.cos(azimuth), radial * Math.sin(azimuth), this.radius * Math.sin(elevation));
	}

	public double cartesianValue(final Vector3dc point) {
		final double dx = (point.x() - this.center.x()) / this.radius;
		final double dy = (point.y() - this.center.y()) / this.radius;
		final double dz = (point.z() - this.center.z()) / this.radius;
		final double ratio = Math.hypot(Math.hypot(dx, dy), dz);
		return ratio * ratio - 1;
	}

	public List<Vector3d> intersect(final ParametricLine line, final double epsilon) {
		final Vector3d delta = line.origin.sub(this.center, new Vector3d());
		final double middle = -delta.dot(line.direction);
		final double distance = VectorMath.length(delta.fma(middle, line.direction)) / this.radius;
		return line.points(PolynomialSolver.unitCircleRoots(distance, epsilon), middle, this.radius, epsilon);
	}

	public SectionSolution intersect(final PlaneEquation plane, final double epsilon) {
		return this.section(plane.cartesianValue(this.center), plane.normal, epsilon);
	}

	private SectionSolution section(final double height, final Vector3dc normal, final double epsilon) {
		final double fraction = Math.abs(height) / this.radius;
		if (fraction > 1 + epsilon) {
			return SectionSolution.NONE;
		}
		final Vector3d projected = new Vector3d(this.center).fma(-height, normal);
		if (fraction >= 1 - epsilon) {
			return SectionSolution.point(projected);
		}
		final double sectionRadius = this.radius * Math.sqrt((1 - fraction) * (1 + fraction));
		return SectionSolution.circle(projected, normal, sectionRadius);
	}

	public SectionSolution intersect(final SphereEquation other, final double epsilon) {
		final Vector3d axis = other.center.sub(this.center, new Vector3d());
		final double distance = VectorMath.length(axis);
		final double tolerance = epsilon * Math.max(this.radius, other.radius);
		final double radiusDifference = this.radius - other.radius;
		if (distance <= tolerance) {
			return Math.abs(radiusDifference) <= tolerance ? SectionSolution.COINCIDENT : SectionSolution.NONE;
		}
		if (distance < Math.abs(radiusDifference) - tolerance || distance - this.radius > other.radius + tolerance) {
			return SectionSolution.NONE;
		}
		// Form the half-sum directly so two individually finite radii cannot overflow their sum.
		final double halfSum = this.radius * 0.5 + other.radius * 0.5;
		final double along = distance * 0.5 + radiusDifference / distance * halfSum;
		final Vector3d normal = VectorMath.unit(axis);
		return this.section(-along, normal, epsilon);
	}

	public ConicIntersection intersect(final ConicEquation conic, final double epsilon) {
		final SectionSolution section = this.intersect(conic.plane(), epsilon);
		switch (section.kind()) {
		case NONE:
			return new ConicIntersection(false, Collections.emptyList());
		case POINT:
			return new ConicIntersection(false,
					conic.contains(section.center(), epsilon) ? Collections.singletonList(section.center()) : Collections.emptyList());
		case CIRCLE:
			final Vector3d normal = section.normal();
			final ConicEquation circle = new ConicEquation(3,
					false,
					section.center(),
					normal,
					VectorMath.tangent(normal),
					section.radius(),
					section.radius());
			return circle.intersect(conic, epsilon);
		default:
			throw new AssertionError(section.kind());
		}
	}

}
