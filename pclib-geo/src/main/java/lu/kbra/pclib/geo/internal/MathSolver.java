package lu.kbra.pclib.geo.internal;

import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Small linear and quadratic solvers shared by the four geometry APIs. */
public final class MathSolver {

	private MathSolver() {
	}

	public static double[] quadratic(final double a, final double b, final double c, final double epsilon) {
		if (!Double.isFinite(a) || !Double.isFinite(b) || !Double.isFinite(c)) {
			throw new UnsupportedOperationException("Polynomial coefficients exceed the numeric range");
		}
		final double scale = Math.max(Math.abs(a), Math.max(Math.abs(b), Math.abs(c)));
		if (scale == 0) {
			throw new UnsupportedOperationException("The equation is satisfied for every parameter");
		}
		final double aa = a / scale;
		final double bb = b / scale;
		final double cc = c / scale;
		if (aa == 0) {
			return bb == 0 ? new double[0] : new double[] { -cc / bb };
		}
		final double square = bb * bb;
		final double product = 4 * aa * cc;
		final double discriminant = square - product;
		final double threshold = epsilon * (square + Math.abs(product));
		if (discriminant < -threshold) {
			return new double[0];
		}
		if (discriminant <= threshold) {
			return new double[] { -bb / (2 * aa) };
		}
		final double q = -0.5 * (bb + Math.copySign(Math.sqrt(discriminant), bb));
		final double first = q / aa;
		final double second = cc / q;
		return new double[] { Math.min(first, second), Math.max(first, second) };
	}

	/** Solves a pair of plane equations when their normals are independent. */
	static Vector3d planeOrigin(final Vector3dc firstNormal, final double firstOffset,
			final Vector3dc secondNormal, final double secondOffset, final Vector3dc direction) {
		final Vector3d first = secondNormal.cross(direction, new Vector3d()).mul(firstOffset);
		final Vector3d second = direction.cross(firstNormal, new Vector3d()).mul(secondOffset);
		return first.add(second).div(direction.lengthSquared());
	}
}
