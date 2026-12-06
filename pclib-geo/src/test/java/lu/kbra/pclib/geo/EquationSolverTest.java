package lu.kbra.pclib.geo;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import lu.kbra.pclib.geo.internal.MathSolver;
import lu.kbra.pclib.geo.internal.MathSolver.AffineSolution;
import lu.kbra.pclib.geo.internal.MathSolver.Kind;
import lu.kbra.pclib.geo.internal.MathSolver.Roots;

class EquationSolverTest {

	private static final double EPSILON = 1e-12;

	@Test
	void classifiesAffineSystemsAndReturnsANullSpaceBasis() {
		final AffineSolution line = MathSolver.linear(3, EPSILON, EPSILON,
				new double[] { 1, 0, 1, 2 }, new double[] { 0, 1, -1, 3 });
		assertEquals(Kind.PARAMETRIC, line.kind());
		assertArrayEquals(new double[] { 2, 3, 0 }, line.origin(), EPSILON);
		assertArrayEquals(new double[] { -1, 1, 1 }, line.basis()[0], EPSILON);
		assertEquals(Kind.SINGLE, MathSolver.linear(1, EPSILON, EPSILON, new double[] { 2, 4 }).kind());
		assertEquals(Kind.INFINITE, MathSolver.linear(2, EPSILON, EPSILON, new double[] { 0, 0, 0 }).kind());
		assertEquals(Kind.NONE, MathSolver.linear(2, EPSILON, EPSILON,
				new double[] { 1, 1, 1 }, new double[] { 2, 2, 3 }).kind());
	}

	@Test
	void findsAllDistinctRealRootsThroughQuarticDegree() {
		final Roots cubic = MathSolver.polynomial(EPSILON, 6, -7, 0, 1);
		assertArrayEquals(new double[] { -3, 1, 2 }, cubic.values(), EPSILON);
		final Roots quartic = MathSolver.polynomial(EPSILON, 4, 0, -5, 0, 1);
		assertEquals(Kind.MULTIPLE, quartic.kind());
		assertArrayEquals(new double[] { -2, -1, 1, 2 }, quartic.values(), EPSILON);
		assertArrayEquals(new double[] { -2, 1 }, MathSolver.polynomial(EPSILON, 4, -4, -3, 2, 1).values(), EPSILON);
		assertEquals(Kind.SINGLE, MathSolver.polynomial(EPSILON, 1, -4, 6, -4, 1).kind());
		assertEquals(Kind.NONE, MathSolver.polynomial(EPSILON, 1, 0, 0, 0, 1).kind());
		assertEquals(Kind.INFINITE, MathSolver.polynomial(EPSILON, 0, 0, 0).kind());
		assertThrows(UnsupportedOperationException.class, () -> MathSolver.polynomial(EPSILON, 0, 0, 0, 0, 0, 1));
	}
}
