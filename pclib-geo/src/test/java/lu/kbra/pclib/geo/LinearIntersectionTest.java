package lu.kbra.pclib.geo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Vector2d;
import org.joml.Vector2f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import lu.kbra.pclib.geo.d2.Line2d;
import lu.kbra.pclib.geo.d2.Line2f;
import lu.kbra.pclib.geo.d2.Ray2d;
import lu.kbra.pclib.geo.d2.Ray2f;
import lu.kbra.pclib.geo.d2.Segment2dc;
import lu.kbra.pclib.geo.d2.Vertex2dc;
import lu.kbra.pclib.geo.d2.Vertex2f;
import lu.kbra.pclib.geo.d3.Line3d;
import lu.kbra.pclib.geo.d3.Line3f;
import lu.kbra.pclib.geo.d3.Ray3d;
import lu.kbra.pclib.geo.d3.Ray3dc;
import lu.kbra.pclib.geo.d3.Segment3d;
import lu.kbra.pclib.geo.d3.Segment3f;
import lu.kbra.pclib.geo.d3.Vertex3fc;

class LinearIntersectionTest {

	@Test
	void collinearRaysReturnASegmentOrTouchingVertex() {
		final Ray2d right = new Ray2d(new Vector2d(0, 0), new Vector2d(2, 0));
		final Ray2d left = new Ray2d(new Vector2d(3, 0), new Vector2d(-2, 0));
		final Segment2dc overlap = assertInstanceOf(Segment2dc.class, right.intersections(left).thirdOption().get());
		assertEquals(0, overlap.origin().x());
		assertEquals(3, overlap.end().x());
		assertTrue(left.intersections(right).thirdOption().get().contains(overlap.at(0.5)));

		final Ray2d touching = new Ray2d(new Vector2d(), new Vector2d(-1, 0));
		assertInstanceOf(Vertex2dc.class, right.intersections(touching).secondOption().get());
		final Ray2d separated = new Ray2d(new Vector2d(-1, 0), new Vector2d(-1, 0));
		assertTrue(right.intersections(separated).firstOption().isPresent());
	}

	@Test
	void floatAndSpatialOverlapsRetainTheCorrectDimensionAndDirection() {
		final Line2f first = new Line2f(new Vector2f(), new Vector2f(1, 0));
		final Line2f second = new Line2f(new Vector2f(3, 0), new Vector2f(-2, 0));
		assertInstanceOf(Line2f.class, first.intersections(second).thirdOption().get());

		final Line3d line = new Line3d(new Vector3d(), new Vector3d(0, 0, 1));
		final Ray3d downward = new Ray3d(new Vector3d(0, 0, 2), new Vector3d(0, 0, -1));
		final Ray3dc ray = assertInstanceOf(Ray3dc.class, line.intersections(downward).thirdOption().get());
		assertEquals(2, ray.origin().z());
		assertTrue(ray.contains(new Vector3d(0, 0, -1)));
		assertFalse(ray.contains(new Vector3d(0, 0, 3)));
		final Segment3d distant = new Segment3d(new Vector3d(0, 0, 4), new Vector3d(0, 0, 5));
		assertTrue(ray.intersections(distant).firstOption().isPresent());

		final Segment3f segment = new Segment3f(new Vector3f(0, 0, 1), new Vector3f(0, 0, 2));
		final Line3f crossing = new Line3f(new Vector3f(0, 0, 1.5f), new Vector3f(1, 0, 0));
		final Vertex3fc point = assertInstanceOf(Vertex3fc.class, crossing.intersections(segment).secondOption().get());
		assertEquals(1.5f, point.z());
	}

	@Test
	void nearParallelClassificationUsesTheSelectedAngularTolerance() {
		final Line2f xAxis = new Line2f(new Vector2f(), new Vector2f(1, 0));
		final Ray2f shallow = new Ray2f(new Vector2f(0, 1), new Vector2f(1, -1e-6f));
		assertTrue(xAxis.intersections(shallow).firstOption().isPresent());
		final Vertex2f point = assertInstanceOf(Vertex2f.class,
				xAxis.intersections(shallow, new GeometryTolerance(1e-5, 1e-8)).secondOption().get());
		assertEquals(1e6f, point.x(), 0.125f);
		assertThrows(IllegalArgumentException.class, () -> new GeometryTolerance(-1, 0));
	}
}
