package lu.kbra.pclib.geo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.joml.Vector2d;
import org.joml.Vector2f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import lu.kbra.pclib.geo.d2.Circle2d;
import lu.kbra.pclib.geo.d2.Circle2f;
import lu.kbra.pclib.geo.d2.Ellipse2d;
import lu.kbra.pclib.geo.d2.Vertex2d;
import lu.kbra.pclib.geo.d3.Circle3f;
import lu.kbra.pclib.geo.d3.Ellipse3d;
import lu.kbra.pclib.geo.d3.Line3d;
import lu.kbra.pclib.geo.d3.Line3f;
import lu.kbra.pclib.geo.d3.Plane3d;
import lu.kbra.pclib.geo.d3.Plane3f;
import lu.kbra.pclib.geo.d3.Sphere3d;
import lu.kbra.pclib.geo.d3.Vertex3d;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;

class TypedIntersectionTest {

	@Test
	void planeLineReturnsNoneAPointOrTheLine() {
		final Plane3d plane = new Plane3d(new Vector3d(), new Vector3d(0, 0, 1));
		final Line3d above = new Line3d(new Vector3d(0, 0, 1), new Vector3d(1, 0, 0));
		final Line3d crossing = new Line3d(new Vector3d(0, 0, 1), new Vector3d(0, 0, -1));
		final Line3d contained = new Line3d(new Vector3d(), new Vector3d(1, 0, 0));

		final Result3<None, Vertex3d, Line3d> empty = plane.intersections(above);
		assertSame(None.INSTANCE, empty.getFirst());
		assertEquals(0, empty.selectedIndex());
		assertEquals("none", empty.fold(none -> "none", point -> "point", line -> "line"));
		assertEquals(0, plane.intersections(crossing).getSecond().z());
		assertTrue(contained.intersections(plane).getThird().contains(new Vector3d(3, 0, 0)));

		final Plane3f planeF = new Plane3f(new Vector3f(), new Vector3f(0, 0, 1));
		assertTrue(planeF.intersections(new Line3f(new Vector3f(), new Vector3f(0, 1, 0))).thirdOption().isPresent());
		assertTrue(planeF.intersections(new Circle3f(new Vector3f(), new Vector3f(0, 0, 1), 2)).fourthOption().isPresent());
	}

	@Test
	void quarticSubstitutionFindsFourVerticesAndCoincidentCurves() {
		final Ellipse2d wide = new Ellipse2d(new Vector2d(), new Vector2d(1, 0), 3, 2);
		final Ellipse2d tall = new Ellipse2d(new Vector2d(), new Vector2d(0, 1), 3, 2);
		final List<Vertex2d> points = wide.intersections(tall).getThird();
		assertEquals(4, points.size());
		assertTrue(points.stream().allMatch(wide::contains));
		assertTrue(points.stream().allMatch(tall::contains));
		assertTrue(wide.intersections(new Ellipse2d(new Vector2d(), new Vector2d(0, -1), 2, 3)).fourthOption().isPresent());

		final Circle2f first = new Circle2f(new Vector2f(), 1);
		final Circle2f left = new Circle2f(new Vector2f(-2, 0), 1);
		assertEquals(-1, first.intersections(left).getSecond().x());
	}

	@Test
	void closeIntersectionsNearTheHalfAngleSingularityStayDistinct() {
		final Circle2d first = new Circle2d(new Vector2d(), 1);
		final Circle2d second = new Circle2d(new Vector2d(-2 + 2.5e-11, 0), 1);
		final List<Vertex2d> points = first.intersections(second).thirdOption().get();
		assertEquals(2, points.size());
		assertTrue(points.stream().anyMatch(point -> point.y() > 0));
		assertTrue(points.stream().anyMatch(point -> point.y() < 0));
		assertTrue(points.stream().allMatch(first::contains));
		assertTrue(points.stream().allMatch(second::contains));
	}

	@Test
	void sphereAndEllipseUseThePlaneSectionAndThenTheQuartic() {
		final Sphere3d sphere = new Sphere3d(new Vector3d(), 2);
		final Ellipse3d ellipse = new Ellipse3d(new Vector3d(), new Vector3d(0, 0, 1), new Vector3d(1, 0, 0), 3, 1);
		final List<Vertex3d> points = sphere.intersections(ellipse).getThird();
		assertEquals(4, points.size());
		assertTrue(points.stream().allMatch(sphere::contains));
		assertTrue(points.stream().allMatch(ellipse::contains));
		assertTrue(sphere.intersections(sphere).fourthOption().isPresent());
	}
}
