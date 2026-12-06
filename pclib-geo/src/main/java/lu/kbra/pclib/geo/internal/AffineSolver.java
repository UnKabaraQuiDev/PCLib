package lu.kbra.pclib.geo.internal;

import java.util.Arrays;

/** Solves augmented linear systems [A | b] by partial-pivot row reduction. */
public final class AffineSolver {

	private AffineSolver() {
	}

	public enum Kind {
		NONE,
		SINGLE,
		PARAMETRIC,
		INFINITE
	}

	public static final class Solution {
		private static final Solution NONE = new Solution(Kind.NONE, new double[0], new double[0][]);

		private final Kind kind;
		private final double[] origin;
		private final double[][] basis;

		private Solution(final Kind kind, final double[] origin, final double[][] basis) {
			this.kind = kind;
			this.origin = origin;
			this.basis = basis;
		}

		public Kind kind() {
			return this.kind;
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

	public static Solution
			solve(final int variables, final double pivotTolerance, final double residualTolerance, final double[]... equations) {
		if (variables < 1) {
			throw new IllegalArgumentException("Expected at least one variable");
		}
		if (!Double.isFinite(pivotTolerance) || pivotTolerance < 0 || !Double.isFinite(residualTolerance) || residualTolerance < 0) {
			throw new IllegalArgumentException("Tolerances must be finite and nonnegative");
		}

		final double[][] rows = AffineSolver.copyRows(variables, equations);
		final int[] pivotRows = new int[variables];
		Arrays.fill(pivotRows, -1);

		int rank = 0;
		for (int column = 0; column < variables && rank < rows.length; column++) {
			final int largest = AffineSolver.largestPivot(rows, rank, column);
			if (Math.abs(rows[largest][column]) <= pivotTolerance) {
				continue;
			}
			AffineSolver.eliminate(rows, rank, largest, column);
			pivotRows[column] = rank++;
		}
		for (int row = rank; row < rows.length; row++) {
			if (Math.abs(rows[row][variables]) > residualTolerance) {
				return Solution.NONE;
			}
		}
		return AffineSolver.describe(rows, pivotRows, rank);
	}

	private static double[][] copyRows(final int variables, final double[][] equations) {
		final double[][] rows = new double[equations.length][];
		for (int index = 0; index < equations.length; index++) {
			final double[] row = equations[index];
			if (row.length != variables + 1) {
				throw new IllegalArgumentException("Wrong augmented row length");
			}
			for (final double coefficient : row) {
				AffineSolver.finite(coefficient);
			}
			rows[index] = row.clone();
		}
		return rows;
	}

	private static int largestPivot(final double[][] rows, final int first, final int column) {
		int largest = first;
		for (int row = first + 1; row < rows.length; row++) {
			if (Math.abs(rows[row][column]) > Math.abs(rows[largest][column])) {
				largest = row;
			}
		}
		return largest;
	}

	private static void eliminate(final double[][] rows, final int rank, final int largest, final int column) {
		final double[] pivot = rows[largest];
		rows[largest] = rows[rank];
		rows[rank] = pivot;

		final double divisor = pivot[column];
		for (int entry = 0; entry < pivot.length; entry++) {
			pivot[entry] = AffineSolver.finite(pivot[entry] / divisor);
		}
		for (int index = 0; index < rows.length; index++) {
			if (index == rank) {
				continue;
			}
			final double[] row = rows[index];
			final double factor = row[column];
			for (int entry = 0; entry < pivot.length; entry++) {
				row[entry] = AffineSolver.finite(row[entry] - factor * pivot[entry]);
			}
		}
	}

	private static Solution describe(final double[][] rows, final int[] pivotRows, final int rank) {
		final int variables = pivotRows.length;
		final double[] origin = new double[variables];
		final double[][] basis = new double[variables - rank][variables];
		int freeIndex = 0;
		for (int column = 0; column < variables; column++) {
			if (pivotRows[column] >= 0) {
				origin[column] = rows[pivotRows[column]][variables];
			} else {
				final double[] direction = basis[freeIndex++];
				direction[column] = 1;
				for (int pivot = 0; pivot < variables; pivot++) {
					if (pivotRows[pivot] >= 0) {
						direction[pivot] = -rows[pivotRows[pivot]][column];
					}
				}
			}
		}
		final Kind kind = rank == variables ? Kind.SINGLE
				: rank == 0 ? Kind.INFINITE
				: Kind.PARAMETRIC;
		return new Solution(kind, origin, basis);
	}

	private static double finite(final double value) {
		if (!Double.isFinite(value)) {
			throw new UnsupportedOperationException("The linear system exceeds the numeric range");
		}
		return value;
	}
}
