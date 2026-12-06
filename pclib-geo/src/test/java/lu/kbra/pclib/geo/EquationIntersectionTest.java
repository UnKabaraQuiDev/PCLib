package lu.kbra.pclib.geo;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import lu.kbra.pclib.geo.equation.ConicEquation;
import lu.kbra.pclib.geo.equation.LinearIntersection;
import lu.kbra.pclib.geo.equation.ParametricLine;
import lu.kbra.pclib.geo.equation.PlaneEquation;

class EquationIntersectionTest {

	private static final double EPSILON = 1e-10;

	@Test
	void planeUsesItsOwnCartesianCoefficientsForEvaluationAndSubstitution() {
		final Vector3d origin = new Vector3d(1, 2, 3);
		final Vector3d normal = new Vector3d(0, 0, 5);
		final PlaneEquation plane = new PlaneEquation(origin, normal);
		origin.zero();
		normal.zero();

		assertEquals(4, plane.cartesianValue(new Vector3d(10, -10, 7)), EPSILON);
		assertEquals(0, plane.cartesianValue(new Vector3d(plane.evaluate(3, -2))), EPSILON);

		final ParametricLine crossing = new ParametricLine(new Vector3d(1, 2, 1), new Vector3d(0, 0, 4), 0, 1);
		final LinearIntersection point = plane.intersect(crossing, EPSILON);
		assertEquals(LinearIntersection.Kind.POINT, point.kind());
		assertEquals(3, point.origin().z(), EPSILON);

		final ParametricLine below = new ParametricLine(new Vector3d(1, 2, 1), new Vector3d(0, 0, 1), 0, 1);
		assertEquals(LinearIntersection.Kind.NONE, plane.intersect(below, EPSILON).kind());
	}

	@Test
	void lineOwnsItsDomainAndConicUsesItToClipSubstitutionRoots() {
		final Vector3d origin = new Vector3d(-2, 0, 0);
		final Vector3d direction = new Vector3d(4, 0, 0);
		final ParametricLine line = new ParametricLine(2, origin, direction, 0, 0.5);
		origin.zero();
		direction.zero();
		line.direction().zero();
		assertArrayEquals(new double[] { 0, 0 }, line.evaluate(0.5), EPSILON);

		final ConicEquation disk = new ConicEquation(2, true, new Vector3d(),
				new Vector3d(0, 0, 1), new Vector3d(1, 0, 0), 1, 1);
		final List<Vector3d> boundary = disk.intersect(line, EPSILON);
		assertEquals(1, boundary.size());
		assertEquals(-1, boundary.get(0).x, EPSILON);
		assertTrue(Math.abs(disk.cartesianValue(boundary.get(0))) < EPSILON);

		final LinearIntersection chord = disk.clipLine(line, EPSILON);
		assertEquals(LinearIntersection.Kind.SEGMENT, chord.kind());
		assertEquals(-1, chord.origin().x(), EPSILON);
		assertEquals(0, chord.end().x(), EPSILON);
	}
	@Test
	void equationsRejectInputsThatDisagreeWithTheAdvertisedDimensionOrDomain() {
		final Vector3d origin = new Vector3d();
		final Vector3d xAxis = new Vector3d(1, 0, 0);
		assertThrows(IllegalArgumentException.class, () -> new ParametricLine(2, origin, new Vector3d(0, 0, 1), 0, 1));
		assertThrows(IllegalArgumentException.class, () -> new ParametricLine(2, origin, xAxis, 1, 0));
		assertThrows(IllegalArgumentException.class, () -> new ConicEquation(2, false, origin,
				new Vector3d(0, 1, 0), xAxis, 1, 1));
	}

}
