package lu.kbra.pclib.geo.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Finds the distinct real roots of a univariate polynomial of degree at most four. */
public final class PolynomialSolver {

	private PolynomialSolver() {
	}

	public enum Kind {
		NONE,
		SINGLE,
		MULTIPLE,
		INFINITE
	}

	public static final class Roots {
		private final boolean infinite;
		private final double[] values;

		private Roots(final boolean infinite, final double... values) {
			this.infinite = infinite;
			this.values = values;
		}

		public Kind kind() {
			if (this.infinite) {
				return Kind.INFINITE;
			}
			return this.values.length == 0 ? Kind.NONE
					: this.values.length == 1 ? Kind.SINGLE
					: Kind.MULTIPLE;
		}

		public double[] values() {
			return this.values.clone();
		}
	}

	/** Coefficients are ordered from constant to leading term. Real roots are sorted and distinct. */
	public static Roots solve(final double epsilon, final double... coefficients) {
		PolynomialSolver.checkTolerance(epsilon);
		final double[] polynomial = PolynomialSolver.normalize(coefficients);
		if (polynomial.length <= 3) {
			return PolynomialSolver.solveSmall(polynomial, epsilon);
		}
		final double bound = PolynomialSolver.rootBound(polynomial);
		return PolynomialSolver.isolate(polynomial, epsilon, -bound, bound);
	}

	/** Finds roots on a closed finite interval without computing a global root bound. */
	public static Roots solveBetween(final double minimum, final double maximum, final double epsilon, final double... coefficients) {
		PolynomialSolver.checkTolerance(epsilon);
		if (!Double.isFinite(minimum) || !Double.isFinite(maximum) || minimum >= maximum) {
			throw new IllegalArgumentException("Expected finite, increasing interval bounds");
		}
		return PolynomialSolver.solveInInterval(PolynomialSolver.normalize(coefficients), epsilon, minimum, maximum);
	}

	private static Roots solveInInterval(final double[] polynomial, final double epsilon, final double minimum, final double maximum) {
		if (polynomial.length >= 3) {
			return PolynomialSolver.isolate(polynomial, epsilon, minimum, maximum);
		}
		if (polynomial.length < 2) {
			return PolynomialSolver.solveSmall(polynomial, epsilon);
		}
		final double root = -polynomial[0] / polynomial[1];
		return root >= minimum && root <= maximum ? new Roots(false, root) : new Roots(false);
	}

	private static void checkTolerance(final double epsilon) {
		if (!Double.isFinite(epsilon) || epsilon < 0 || epsilon >= 1) {
			throw new IllegalArgumentException("Root tolerance must be in [0, 1)");
		}
	}

	private static double[] normalize(final double[] coefficients) {
		int length = coefficients.length;
		while (length > 0 && coefficients[length - 1] == 0) {
			length--;
		}
		if (length > 5) {
			throw new UnsupportedOperationException("Polynomial degree exceeds four");
		}
		final double[] normalized = Arrays.copyOf(coefficients, length);
		double scale = 0;
		for (final double coefficient : normalized) {
			if (!Double.isFinite(coefficient)) {
				throw new UnsupportedOperationException("Polynomial coefficients exceed the numeric range");
			}
			scale = Math.max(scale, Math.abs(coefficient));
		}
		for (int index = 0; index < length; index++) {
			normalized[index] /= scale;
		}
		if (length > 0 && normalized[length - 1] == 0) {
			throw new UnsupportedOperationException("The leading coefficient underflowed during normalization");
		}
		return normalized;
	}

	private static Roots solveSmall(final double[] polynomial, final double epsilon) {
		switch (polynomial.length) {
		case 0:
			return new Roots(true);
		case 1:
			return new Roots(false);
		case 2:
			return new Roots(false, PolynomialSolver.finite(-polynomial[0] / polynomial[1]));
		case 3:
			return PolynomialSolver.quadraticRoots(polynomial[2], polynomial[1], polynomial[0], epsilon);
		default:
			throw new IllegalArgumentException("Expected an equation of degree two or less");
		}
	}

	private static double rootBound(final double[] polynomial) {
		final int degree = polynomial.length - 1;
		double bound = 1;
		for (int index = 0; index < degree; index++) {
			bound = Math.max(bound, 1 + Math.abs(polynomial[index] / polynomial[degree]));
		}
		return PolynomialSolver.finite(bound);
	}

	public static double[] quadratic(final double a, final double b, final double c, final double epsilon) {
		final Roots roots = PolynomialSolver.solve(epsilon, c, b, a);
		if (roots.kind() == Kind.INFINITE) {
			throw new UnsupportedOperationException("The equation is satisfied for every parameter");
		}
		return roots.values();
	}

	public static double[] unitCircleRoots(final double distance, final double epsilon) {
		if (distance > 1 + epsilon) {
			return new double[0];
		}
		final double difference = distance - 1;
		return PolynomialSolver.quadratic(1, 0, Math.abs(difference) <= epsilon ? 0 : difference * (distance + 1), epsilon);
	}

	private static Roots quadraticRoots(final double a, final double b, final double c, final double epsilon) {
		final double square = b * b;
		final double product = 4 * a * c;
		final double discriminant = square - product;
		final double threshold = epsilon * (square + Math.abs(product));
		if (discriminant < -threshold) {
			return new Roots(false);
		}
		if (discriminant <= threshold) {
			return new Roots(false, PolynomialSolver.finite(-b / (2 * a)));
		}
		final double q = -0.5 * (b + Math.copySign(Math.sqrt(discriminant), b));
		final double first = PolynomialSolver.finite(q / a);
		final double second = PolynomialSolver.finite(c / q);
		return new Roots(false, Math.min(first, second), Math.max(first, second));
	}

	/** Derivative roots split the domain into monotone intervals. */
	private static Roots isolate(final double[] coefficients, final double epsilon, final double minimum, final double maximum) {
		final double[] derivative = new double[coefficients.length - 1];
		for (int index = 0; index < derivative.length; index++) {
			derivative[index] = (index + 1) * coefficients[index + 1];
		}
		final double[] critical = PolynomialSolver
				.solveInInterval(PolynomialSolver.normalize(derivative), epsilon, minimum, maximum).values;

		final List<Double> roots = new ArrayList<>();
		double low = minimum;
		int lowSign = PolynomialSolver.sign(coefficients, low, epsilon);
		if (lowSign == 0) {
			roots.add(low);
		}
		for (int index = 0; index <= critical.length; index++) {
			final double high = index == critical.length ? maximum : critical[index];
			if (high <= low) {
				continue;
			}
			final int highSign = PolynomialSolver.sign(coefficients, high, epsilon);
			if (highSign == 0) {
				roots.add(high);
			} else if (lowSign * highSign < 0) {
				roots.add(PolynomialSolver.bisect(coefficients, low, high, lowSign));
			}
			low = high;
			lowSign = highSign;
		}
		return new Roots(false, roots.stream().mapToDouble(Double::doubleValue).toArray());
	}

	private static double bisect(final double[] coefficients, double low, double high, final int lowSign) {
		for (int iteration = 0; iteration < 2048; iteration++) {
			final double middle = low * 0.5 + high * 0.5;
			final int middleSign = PolynomialSolver.sign(coefficients, middle, 0);
			if (middleSign == 0 || middle == low || middle == high) {
				return middle;
			}
			if (middleSign == lowSign) {
				low = middle;
			} else {
				high = middle;
			}
		}
		throw new UnsupportedOperationException("Unable to isolate a real polynomial root");
	}

	private static int sign(final double[] coefficients, final double x, final double epsilon) {
		// For large x evaluate p(x)/|x|^degree, avoiding overflow in Horner's method.
		final boolean reciprocal = Math.abs(x) > 1;
		final double argument = reciprocal ? 1 / x : x;
		double value = 0;
		double magnitude = 0;
		for (int index = 0; index < coefficients.length; index++) {
			final double coefficient = coefficients[reciprocal ? index : coefficients.length - 1 - index];
			value = value * argument + coefficient;
			magnitude = magnitude * Math.abs(argument) + Math.abs(coefficient);
		}
		if (reciprocal && x < 0 && coefficients.length % 2 == 0) {
			value = -value;
		}
		return Math.abs(value) <= epsilon * magnitude ? 0
				: value > 0 ? 1
				: -1;
	}

	private static double finite(final double value) {
		if (!Double.isFinite(value)) {
			throw new UnsupportedOperationException("The solution exceeds the numeric range");
		}
		return value;
	}

}
