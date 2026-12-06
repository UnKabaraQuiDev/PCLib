package lu.kbra.pclib.geo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import lu.kbra.pclib.geo.d3.Line3d;
import lu.kbra.pclib.geo.d3.Line3f;
import lu.kbra.pclib.geo.d3.Plane3d;
import lu.kbra.pclib.geo.d3.Plane3f;
import lu.kbra.pclib.geo.d3.Ray3d;
import lu.kbra.pclib.geo.d3.Ray3f;
import lu.kbra.pclib.geo.d3.Segment3d;
import lu.kbra.pclib.geo.d3.Segment3f;
import lu.kbra.pclib.geo.d3.Vertex3d;
import lu.kbra.pclib.geo.d3.Vertex3f;

class PlaneProjectionTest {

	private static final double EPSILON = 1e-10;

	@Test
	void projectsVertexAndObliqueLineOntoATranslatedPlane() {
		final Plane3d plane = new Plane3d(new Vector3d(0, 0, 3), new Vector3d(0, 0, 2));
		final Vertex3d source = new Vertex3d(4, -2, 8);
		final Vertex3d foot = source.projected(plane);
		assertEquals(4, foot.x(), EPSILON);
		assertEquals(-2, foot.y(), EPSILON);
		assertEquals(3, foot.z(), EPSILON);
		assertEquals(8, source.z(), EPSILON);

		final Line3d line = new Line3d(source, new Vector3d(2, 1, -3));
		final Line3d projected = line.projected(plane).secondOption().get();
		assertNotSame(line, projected);
		for (final double parameter : new double[] { -2, 0, 1.5 }) {
			assertEquals(0, projected.at(parameter).distance(line.at(parameter).projected(plane)), EPSILON);
			assertTrue(plane.contains(projected.at(parameter)));
		}
	}

	@Test
	void normalLinesCollapseAndLinesAlreadyOnPlaneAreCopied() {
		final Vector3d normal = new Vector3d(1, 2, 3);
		final Plane3d plane = new Plane3d(new Vector3d(2, 0, -1), normal);
		final Line3d normalLine = new Line3d(new Vector3d(5, 6, 8), normal.mul(7, new Vector3d()));
		final Vertex3d foot = normalLine.projected(plane).firstOption().get();
		assertTrue(plane.contains(foot));
		assertTrue(normalLine.contains(foot));

		final Line3d inPlane = new Line3d(new Vector3d(plane.origin()), new Vector3d(-2, 1, 0));
		final Line3d copy = inPlane.projected(plane).secondOption().get();
		assertNotSame(inPlane, copy);
		assertEquals(0, copy.at(4).distance(inPlane.at(4)), EPSILON);
	}

	@Test
	void preservesRayOrientationAndSegmentEndpoints() {
		final Plane3d plane = new Plane3d(new Vector3d(), new Vector3d(1, 0, 0));
		final Ray3d ray = new Ray3d(new Vector3d(3, 1, 0), new Vector3d(-3, 2, -1));
		final Ray3d projected = ray.projected(plane).secondOption().get();
		assertTrue(projected.contains(new Vector3d(0, 3, -1)));
		assertFalse(projected.contains(new Vector3d(0, -1, 1)));

		final Segment3d segment = new Segment3d(new Vector3d(2, 1, 3), new Vector3d(4, 5, 7));
		final Segment3d chord = segment.projected(plane).secondOption().get();
		assertEquals(0, chord.at(0).distance(segment.at(0).projected(plane)), EPSILON);
		assertEquals(0, chord.at(1).distance(segment.at(1).projected(plane)), EPSILON);
		assertFalse(chord.contains(new Vector3d(0, 9, 11)));

		assertTrue(new Ray3d(new Vector3d(2, 1, 3), new Vector3d(1, 0, 0)).projected(plane).firstOption().isPresent());
		assertTrue(new Segment3d(new Vector3d(2, 1, 3), new Vector3d(4, 1, 3)).projected(plane).firstOption().isPresent());
	}

	@Test
	void floatProjectionsHandleBothOutcomesAndEndpointRounding() {
		final Plane3f plane = new Plane3f(new Vector3f(0, 2, 0), new Vector3f(0, 1, 0));
		final Vertex3f foot = new Vertex3f(1, 3, 4).projected(plane);
		assertEquals(2, foot.y());
		final Line3f line = new Line3f(new Vector3f(1, 4, 0), new Vector3f(2, 1, 0));
		assertEquals(0, line.projected(plane).secondOption().get().at(2).distance(line.at(2).projected(plane)), 1e-5);
		assertTrue(new Line3f(new Vector3f(), new Vector3f(0, 2, 0)).projected(plane).firstOption().isPresent());
		assertTrue(new Ray3f(new Vector3f(), new Vector3f(1, 1, 0)).projected(plane).secondOption().isPresent());
		assertTrue(new Ray3f(new Vector3f(), new Vector3f(0, 1, 0)).projected(plane).firstOption().isPresent());

		final Segment3f segment = new Segment3f(new Vector3f(0, 1, 0), new Vector3f(1, 2, 3));
		assertTrue(segment.projected(plane).secondOption().isPresent());
		final Plane3f tilted = new Plane3f(new Vector3f(), new Vector3f(1e-4f, 1, 0));
		final Segment3f rounded = new Segment3f(new Vector3f(1e8f, 0, 0), new Vector3f(1e8f, 2, 0));
		assertTrue(rounded.projected(tilted).firstOption().isPresent());
	}
}
