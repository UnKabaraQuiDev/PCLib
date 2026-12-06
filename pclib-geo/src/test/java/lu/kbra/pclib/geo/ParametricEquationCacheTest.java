package lu.kbra.pclib.geo;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;

import org.joml.Vector2d;
import org.joml.Vector2f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import lu.kbra.pclib.geo.d2.Circle2f;
import lu.kbra.pclib.geo.d2.Segment2d;
import lu.kbra.pclib.geo.d2.Vertex2f;
import lu.kbra.pclib.geo.d3.Disk3f;
import lu.kbra.pclib.geo.d3.Line3d;
import lu.kbra.pclib.geo.d3.Plane3d;
import lu.kbra.pclib.geo.d3.Sphere3f;
import lu.kbra.pclib.geo.d3.Vertex3d;
import lu.kbra.pclib.geo.equation.ParametricEquation;

class ParametricEquationCacheTest {

	private static final double EPSILON = 1e-8;

	@Test
	void buildsLazilyAndInvalidatesOnlyAfterSuccessfulSet() throws ReflectiveOperationException {
		final Segment2d segment = new Segment2d(new Vector2d(2, 1), new Vector2d(6, 1));
		final Field cache = Segment2d.class.getDeclaredField("cachedEquation");
		cache.setAccessible(true);
		assertNull(cache.get(segment));

		final ParametricEquation[] equations = segment.equations();
		final ParametricEquation original = equations[0];
		assertSame(original, cache.get(segment));
		assertSame(original, segment.equations()[0]);
		assertEquals(2, original.dimensions());
		assertEquals(1, original.parameterCount());
		assertEquals(0, original.minParameter(0));
		assertEquals(1, original.maxParameter(0));
		assertArrayEquals(new double[] { 4, 1 }, original.evaluate(0.5), EPSILON);

		equations[0] = null;
		original.evaluate(0.5)[0] = -100;
		assertSame(original, segment.equations()[0]);
		assertThrows(IllegalArgumentException.class, () -> segment.set(new Vector2d(), new Vector2d()));
		assertSame(original, segment.equation());

		segment.set(new Vector2d(), new Vector2d(10, 0));
		assertNull(cache.get(segment));
		assertNotSame(original, segment.equation());
		assertArrayEquals(new double[] { 5, 0 }, segment.equation().evaluate(0.5), EPSILON);
		assertArrayEquals(new double[] { 4, 1 }, original.evaluate(0.5), EPSILON);
	}

	@Test
	void intersectionsReuseTheOperandsAndObservePlaneAndLineChanges() {
		final Plane3d plane = new Plane3d(new Vector3d(), new Vector3d(0, 0, 1));
		final Line3d line = new Line3d(new Vector3d(), new Vector3d(0, 0, 1));
		final ParametricEquation planeBefore = plane.equation();
		final ParametricEquation lineBefore = line.equation();
		assertEquals(0, plane.intersections(line).getSecond().z());
		assertSame(planeBefore, plane.equation());
		assertSame(lineBefore, line.equation());

		plane.set(new Vector3d(0, 0, 3), new Vector3d(0, 0, 1));
		assertEquals(3, plane.intersections(line).getSecond().z());
		assertNotSame(planeBefore, plane.equation());
		line.set(new Vector3d(), new Vector3d(1, 0, 0));
		assertTrue(plane.intersections(line).firstOption().isPresent());
		assertNotSame(lineBefore, line.equation());
	}

	@Test
	void conicsAndSpheresExposeImmutableParameterizations() {
		final Vector2f center = new Vector2f(2, 3);
		final Circle2f circle = new Circle2f(center, 4);
		final ParametricEquation circleBefore = circle.equation();
		center.zero();
		assertArrayEquals(new double[] { 6, 3 }, circleBefore.evaluate(0), EPSILON);
		circle.set(new Vector2f(), 2);
		assertArrayEquals(new double[] { 2, 0 }, circle.equation().evaluate(0), EPSILON);

		final Disk3f disk = new Disk3f(new Vector3f(1, 2, 3), new Vector3f(0, 0, 1), 2);
		final ParametricEquation diskEquation = disk.equation();
		assertEquals(2, diskEquation.parameterCount());
		assertArrayEquals(new double[] { 1, 2, 3 }, diskEquation.evaluate(0, 0), EPSILON);
		assertThrows(IllegalArgumentException.class, () -> diskEquation.evaluate(0));
		assertThrows(IllegalArgumentException.class, () -> diskEquation.evaluate(0, 2));

		final Sphere3f sphere = new Sphere3f(new Vector3f(), 2);
		final ParametricEquation sphereBefore = sphere.equations()[0];
		assertArrayEquals(new double[] { 0, 0, 2 }, sphereBefore.evaluate(0, Math.PI / 2), EPSILON);
		sphere.set(new Vector3f(), 5);
		assertNotSame(sphereBefore, sphere.equation());
		assertArrayEquals(new double[] { 5, 0, 0 }, sphere.equation().evaluate(0, 0), EPSILON);
	}

	@Test
	void numericIntersectionResultsDoNotExposeCachedCoordinateStorage() {
		final Line3d line = new Line3d(new Vector3d(1, 2, 3), new Vector3d(0, 0, 1));
		final Vector3d result = line.equation().intersect(line.equation(), EPSILON, EPSILON).origin();
		result.zero();
		assertArrayEquals(new double[] { 1, 2, 3 }, line.equation().evaluate(0), EPSILON);

		final Plane3d plane = new Plane3d(new Vector3d(), new Vector3d(0, 0, 1));
		final Sphere3f sphere = new Sphere3f(new Vector3f(), 2);
		final Vector3d normal = sphere.equation().intersect(plane.equation(), EPSILON).normal();
		normal.zero();
		assertEquals(3, plane.cartesianValue(new Vector3d(0, 0, 3)), EPSILON);
	}

	@Test
	void vertexCacheObservesJomlSettersAndDirectComponentWrites() {
		final Vertex3d spatial = new Vertex3d(1, 2, 3);
		final ParametricEquation original = spatial.equation();
		assertSame(original, spatial.equations()[0]);
		spatial.x = 7;
		assertNotSame(original, spatial.equation());
		assertArrayEquals(new double[] { 7, 2, 3 }, spatial.equation().evaluate(), EPSILON);
		assertArrayEquals(new double[] { 1, 2, 3 }, original.evaluate(), EPSILON);

		final Vertex2f planar = new Vertex2f(1, 2);
		final ParametricEquation beforeAdd = planar.equation();
		planar.add(5, 0);
		assertNotSame(beforeAdd, planar.equation());
		assertArrayEquals(new double[] { 6, 2 }, planar.equation().evaluate(), EPSILON);
	}
}
