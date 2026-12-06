package lu.kbra.pclib.geo.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Real univariate and affine-system solvers. Coefficients and solutions have no geometry types. */
public final class MathSolver {

	private MathSolver() {
	}

	public enum Kind { NONE, SINGLE, MULTIPLE, PARAMETRIC, INFINITE }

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
			return this.values.length == 0 ? Kind.NONE : this.values.length == 1 ? Kind.SINGLE : Kind.MULTIPLE;
		}

		public double[] values() {
			return this.values.clone();
		}
	}

	/** Coefficients are ordered from constant to leading term. Real roots are sorted and distinct. */
	public static Roots polynomial(final double epsilon, final double... coefficients) {
		int degree = coefficients.length - 1;
		while (degree >= 0 && coefficients[degree] == 0) {
			degree--;
		}
		if (degree < 0) {
			return new Roots(true);
		}
		if (degree > 4) {
			throw new UnsupportedOperationException("Polynomial degree exceeds four");
		}
		final double[] polynomial = Arrays.copyOf(coefficients, degree + 1);
		double scale = 0;
		for (final double coefficient : polynomial) {
			if (!Double.isFinite(coefficient)) {
				throw new UnsupportedOperationException("Polynomial coefficients exceed the numeric range");
			}
			scale = Math.max(scale, Math.abs(coefficient));
		}
		for (int index = 0; index < polynomial.length; index++) {
			polynomial[index] /= scale;
		}
		if (polynomial[degree] == 0) {
			throw new UnsupportedOperationException("The leading coefficient underflowed during normalization");
		}
		switch (degree) {
		case 0:
			return new Roots(false);
		case 1:
			return new Roots(false, finite(-polynomial[0] / polynomial[1]));
		case 2:
			return quadraticRoots(polynomial[2], polynomial[1], polynomial[0], epsilon);
		default:
			return isolate(polynomial, epsilon);
		}
	}

	public static double[] quadratic(final double a, final double b, final double c, final double epsilon) {
		final Roots roots = polynomial(epsilon, c, b, a);
		if (roots.kind() == Kind.INFINITE) {
			throw new UnsupportedOperationException("The equation is satisfied for every parameter");
		}
		return roots.values();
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
			return new Roots(false, finite(-b / (2 * a)));
		}
		final double q = -0.5 * (b + Math.copySign(Math.sqrt(discriminant), b));
		final double first = finite(q / a);
		final double second = finite(c / q);
		return new Roots(false, Math.min(first, second), Math.max(first, second));
	}

	private static Roots isolate(final double[] coefficients, final double epsilon) {
		final int degree = coefficients.length - 1;
		final double[] derivative = new double[degree];
		double bound = 1;
		for (int index = 0; index < degree; index++) {
			bound = Math.max(bound, 1 + Math.abs(coefficients[index] / coefficients[degree]));
			derivative[index] = (index + 1) * coefficients[index + 1];
		}
		finite(bound);
		final double[] critical = polynomial(epsilon, derivative).values();
		final List<Double> roots = new ArrayList<>();
		double low = -bound;
		int lowSign = sign(coefficients, low, epsilon);
		if (lowSign == 0) {
			roots.add(low);
		}
		for (int index = 0; index <= critical.length; index++) {
			final double high = index == critical.length ? bound : critical[index];
			if (high <= low || high > bound) {
				continue;
			}
			final int highSign = sign(coefficients, high, epsilon);
			if (highSign == 0) {
				roots.add(high);
			} else if (lowSign * highSign < 0) {
				roots.add(bisect(coefficients, low, high, lowSign));
			}
			low = high;
			lowSign = highSign;
		}
		return new Roots(false, roots.stream().mapToDouble(Double::doubleValue).toArray());
	}

	private static double bisect(final double[] coefficients, double low, double high, final int lowSign) {
		for (int iteration = 0; iteration < 2048; iteration++) {
			final double middle = low * 0.5 + high * 0.5;
			final int middleSign = sign(coefficients, middle, 0);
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
		return Math.abs(value) <= epsilon * magnitude ? 0 : value > 0 ? 1 : -1;
	}

	private static double finite(final double value) {
		if (!Double.isFinite(value)) {
			throw new UnsupportedOperationException("The solution exceeds the numeric range");
		}
		return value;
	}

	public static final class AffineSolution {
		private final double[] origin;
		private final double[][] basis;

		private AffineSolution(final double[] origin, final double[][] basis) {
			this.origin = origin;
			this.basis = basis;
		}

		public Kind kind() {
			if (this.origin == null) {
				return Kind.NONE;
			}
			return this.basis.length == 0 ? Kind.SINGLE
					: this.basis.length == this.origin.length ? Kind.INFINITE : Kind.PARAMETRIC;
		}

		public int degreesOfFreedom() {
			return this.basis.length;
		}

		public double[] origin() {
			return this.origin.clone();
		}

		public double[][] basis() {
			return Arrays.stream(this.basis).map(double[]::clone).toArray(double[][]::new);
		}
	}

	/** Row-reduces a system stored as [A | b], producing a particular solution and a null-space basis. */
	public static AffineSolution linear(final int variables, final double pivotTolerance,
			final double residualTolerance, final double[]... equations) {
		if (variables < 1) {
			throw new IllegalArgumentException("Expected at least one variable");
		}
		final double[][] rows = Arrays.stream(equations).map(double[]::clone).toArray(double[][]::new);
		for (final double[] row : rows) {
			if (row.length != variables + 1) {
				throw new IllegalArgumentException("Wrong augmented row length");
			}
			for (final double coefficient : row) {
				finite(coefficient);
			}
		}
		final int[] pivots = new int[variables];
		Arrays.fill(pivots, -1);
		int rank = 0;
		for (int col = 0; col < variables && rank < rows.length; col++) {
			int best = rank;
			for (int row = rank + 1; row < rows.length; row++) {
				if (Math.abs(rows[row][col]) > Math.abs(rows[best][col])) {
					best = row;
				}
			}
			if (Math.abs(rows[best][col]) <= pivotTolerance) {
				continue;
			}
			final double[] pivot = rows[best];
			rows[best] = rows[rank];
			rows[rank] = pivot;
			final double divisor = pivot[col];
			for (int entry = 0; entry <= variables; entry++) {
				pivot[entry] /= divisor;
			}
			for (int row = 0; row < rows.length; row++) {
				if (row != rank) {
					final double factor = rows[row][col];
					for (int entry = 0; entry <= variables; entry++) {
						rows[row][entry] -= factor * pivot[entry];
					}
				}
			}
			pivots[col] = rank++;
		}
		for (int row = rank; row < rows.length; row++) {
			if (Math.abs(rows[row][variables]) > residualTolerance) {
				return new AffineSolution(null, null);
			}
		}
		final double[] origin = new double[variables];
		final double[][] basis = new double[variables - rank][variables];
		int freeIndex = 0;
		for (int col = 0; col < variables; col++) {
			if (pivots[col] >= 0) {
				origin[col] = finite(rows[pivots[col]][variables]);
			} else {
				final double[] direction = basis[freeIndex++];
				direction[col] = 1;
				for (int pivot = 0; pivot < variables; pivot++) {
					if (pivots[pivot] >= 0) {
						direction[pivot] = finite(-rows[pivots[pivot]][col]);
					}
				}
			}
		}
		return new AffineSolution(origin, basis);
	}
}
