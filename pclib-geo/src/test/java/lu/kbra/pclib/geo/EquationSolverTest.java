package lu.kbra.pclib.geo;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import lu.kbra.pclib.geo.internal.AffineSolver;
import lu.kbra.pclib.geo.internal.PolynomialSolver;
import lu.kbra.pclib.geo.internal.AffineSolver.Solution;
import lu.kbra.pclib.geo.internal.PolynomialSolver.Roots;

class EquationSolverTest {

	private static final double EPSILON = 1e-12;

	@Test
	void classifiesAffineSystemsAndReturnsANullSpaceBasis() {
		final Solution line = AffineSolver.solve(3, EPSILON, EPSILON,
				new double[] { 1, 0, 1, 2 }, new double[] { 0, 1, -1, 3 });
		assertEquals(AffineSolver.Kind.PARAMETRIC, line.kind());
		assertArrayEquals(new double[] { 2, 3, 0 }, line.origin(), EPSILON);
		assertArrayEquals(new double[] { -1, 1, 1 }, line.basis()[0], EPSILON);
		assertEquals(AffineSolver.Kind.SINGLE, AffineSolver.solve(1, EPSILON, EPSILON, new double[] { 2, 4 }).kind());
		assertEquals(AffineSolver.Kind.INFINITE, AffineSolver.solve(2, EPSILON, EPSILON, new double[] { 0, 0, 0 }).kind());
		assertEquals(AffineSolver.Kind.NONE, AffineSolver.solve(2, EPSILON, EPSILON,
				new double[] { 1, 1, 1 }, new double[] { 2, 2, 3 }).kind());
	}

	@Test
	void findsAllDistinctRealRootsThroughQuarticDegree() {
		final Roots cubic = PolynomialSolver.solve(EPSILON, 6, -7, 0, 1);
		assertArrayEquals(new double[] { -3, 1, 2 }, cubic.values(), EPSILON);
		final Roots quartic = PolynomialSolver.solve(EPSILON, 4, 0, -5, 0, 1);
		assertEquals(PolynomialSolver.Kind.MULTIPLE, quartic.kind());
		assertArrayEquals(new double[] { -2, -1, 1, 2 }, quartic.values(), EPSILON);
		assertArrayEquals(new double[] { -2, 1 }, PolynomialSolver.solve(EPSILON, 4, -4, -3, 2, 1).values(), EPSILON);
		assertEquals(PolynomialSolver.Kind.SINGLE, PolynomialSolver.solve(EPSILON, 1, -4, 6, -4, 1).kind());
		assertEquals(PolynomialSolver.Kind.NONE, PolynomialSolver.solve(EPSILON, 1, 0, 0, 0, 1).kind());
		assertEquals(PolynomialSolver.Kind.INFINITE, PolynomialSolver.solve(EPSILON, 0, 0, 0).kind());
		assertThrows(UnsupportedOperationException.class, () -> PolynomialSolver.solve(EPSILON, 0, 0, 0, 0, 0, 1));
	}
	@Test
	void boundedPolynomialSolvingKeepsEndpointRootsAndExcludesOutsideRoots() {
		assertArrayEquals(new double[] { -1, 0 },
				PolynomialSolver.solveBetween(-1, 1, EPSILON, 0, -2, -1, 1).values(), EPSILON);
		assertArrayEquals(new double[] { -1, 1 },
				PolynomialSolver.solveBetween(-1, 1, EPSILON, 4, 0, -5, 0, 1).values(), EPSILON);
	}

}
