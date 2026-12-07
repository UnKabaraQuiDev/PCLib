package lu.kbra.pclib.geo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.joml.Vector2d;
import org.joml.Vector2f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import lu.kbra.pclib.geo.d2.Circle2d;
import lu.kbra.pclib.geo.d2.Circle2f;
import lu.kbra.pclib.geo.d2.Disk2d;
import lu.kbra.pclib.geo.d2.Disk2f;
import lu.kbra.pclib.geo.d2.Ellipse2d;
import lu.kbra.pclib.geo.d2.Ellipse2f;
import lu.kbra.pclib.geo.d2.Line2d;
import lu.kbra.pclib.geo.d2.Line2f;
import lu.kbra.pclib.geo.d2.Ray2d;
import lu.kbra.pclib.geo.d2.Ray2f;
import lu.kbra.pclib.geo.d2.Segment2d;
import lu.kbra.pclib.geo.d2.Segment2f;
import lu.kbra.pclib.geo.d2.Vertex2d;
import lu.kbra.pclib.geo.d2.Vertex2dc;
import lu.kbra.pclib.geo.d2.Vertex2f;
import lu.kbra.pclib.geo.d2.Vertex2fc;
import lu.kbra.pclib.geo.d3.Circle3d;
import lu.kbra.pclib.geo.d3.Circle3f;
import lu.kbra.pclib.geo.d3.Disk3d;
import lu.kbra.pclib.geo.d3.Disk3f;
import lu.kbra.pclib.geo.d3.Ellipse3d;
import lu.kbra.pclib.geo.d3.Ellipse3f;
import lu.kbra.pclib.geo.d3.Line3d;
import lu.kbra.pclib.geo.d3.Line3f;
import lu.kbra.pclib.geo.d3.Plane3d;
import lu.kbra.pclib.geo.d3.Plane3dc;
import lu.kbra.pclib.geo.d3.Plane3f;
import lu.kbra.pclib.geo.d3.Plane3fc;
import lu.kbra.pclib.geo.d3.Ray3d;
import lu.kbra.pclib.geo.d3.Ray3f;
import lu.kbra.pclib.geo.d3.Segment3d;
import lu.kbra.pclib.geo.d3.Segment3f;
import lu.kbra.pclib.geo.d3.Sphere3d;
import lu.kbra.pclib.geo.d3.Sphere3f;
import lu.kbra.pclib.geo.d3.Vertex3d;
import lu.kbra.pclib.geo.d3.Vertex3dc;
import lu.kbra.pclib.geo.d3.Vertex3f;
import lu.kbra.pclib.geo.d3.Vertex3fc;
import lu.kbra.pclib.geo.internal.PolynomialSolver;

class PrimitiveGeometryTest {

	@Test
	void verticesKeepTheirTypeForMutatingOperationsAndTypedDestinations() {
		final Vertex2d first = new Vertex2d(2, 4).add(1, 0).mul(2).sub(1, 0);
		final Vertex2dc readFirst = first;
		final Vertex2d destination2d = new Vertex2d();
		assertSame(destination2d, readFirst.negate(destination2d));
		assertEquals(0, new Vector2d(-5, -8).distance(destination2d), 1e-8);
		assertEquals(0, new Vector2d(5, 8).distance(first), 1e-8);

		final Vertex2f second = new Vertex2f(2, 4).add(1, 0).div(2);
		final Vertex2fc readSecond = second;
		final Vertex2f destination2f = new Vertex2f();
		assertSame(destination2f, readSecond.add(new Vector2f(1, 2), destination2f));
		assertEquals(0, new Vector2f(2.5f, 4).distance(destination2f), 1e-8);

		final Vertex3d third = new Vertex3d().set(1, 0, 0).normalize();
		final Vertex3dc readThird = third;
		final Vertex3d destination3d = new Vertex3d();
		assertSame(destination3d, readThird.cross(new Vector3d(0, 1, 0), destination3d));
		assertEquals(0, new Vector3d(0, 0, 1).distance(destination3d), 1e-8);

		final Vertex3f fourth = new Vertex3f().set(1, 0, 0).normalize().cross(new Vector3f(0, 1, 0));
		final Vertex3fc readFourth = fourth;
		final Vertex3f destination3f = new Vertex3f();
		assertSame(destination3f, readFourth.mul(2, destination3f));
		assertEquals(0, new Vector3f(0, 0, 2).distance(destination3f), 1e-8);
		assertEquals(0, new Vector3f(0, 0, 1).distance(fourth), 1e-8);
	}

	@Test
	void linearIntersectionsRespectBoundsAndRejectContinuousOverlap() {
		final Line2d xAxis = new Line2d(new Vector2d(), new Vector2d(2, 0));
		final Segment2d down = new Segment2d(new Vector2d(2, 2), new Vector2d(2, -2));
		assertEquals(0, new Vector2d(2, 0).distance(xAxis.intersections(down).secondOption().get()), 1e-8);
		assertEquals(3, xAxis.cartesianValue(new Vector2d(0, 3)));
		assertEquals(0, new Vector2d(2, 0).distance(down.at(0.5)), 1e-8);
		assertFalse(down.contains(new Vector2d(2, -3)));
		assertTrue(xAxis.intersections(new Ray2d(new Vector2d(2, 2), new Vector2d(0, 1))).firstOption().isPresent());

		final Ray2d right = new Ray2d(new Vector2d(), new Vector2d(1, 0));
		final Ray2d left = new Ray2d(new Vector2d(), new Vector2d(-1, 0));
		assertTrue(right.intersections(left).secondOption().isPresent());
		assertTrue(xAxis.intersections(right).thirdOption().isPresent());
		assertTrue(right.intersections(new Segment2d(new Vector2d(-3, 0), new Vector2d(-1, 0))).firstOption().isPresent());

		final Line3d xAxis3 = new Line3d(new Vector3d(), new Vector3d(1, 0, 0));
		assertTrue(xAxis3.intersections(new Line3d(new Vector3d(0, 0, 1), new Vector3d(0, 1, 0))).firstOption().isPresent());
		assertEquals(0,
				new Vector3d(1, 0, 0)
						.distance(xAxis3.intersections(new Segment3d(new Vector3d(1, -1, 0), new Vector3d(1, 1, 0))).secondOption().get()),
				1e-8);
		assertThrows(IllegalArgumentException.class, () -> new Ray3d(new Vector3d(), new Vector3d()));
	}

	@Test
	void conicsUseTheirLocalAxesAndDistinguishCurvesFromDisks() {
		final Ellipse2d ellipse = new Ellipse2d(new Vector2d(1, 1), new Vector2d(0, 1), 3, 1);
		final Line2d horizontal = new Line2d(new Vector2d(-4, 1), new Vector2d(1, 0));
		final List<Vertex2d> points = horizontal.intersections(ellipse).thirdOption().get();
		assertEquals(2, points.size());
		assertEquals(0, points.get(0).x(), 1e-10);
		assertEquals(2, points.get(1).x(), 1e-10);
		assertTrue(ellipse.contains(ellipse.at(Math.PI / 3)));
		assertFalse(ellipse.contains(ellipse.center()));

		final Circle2d circle = new Circle2d(new Vector2d(), 2);
		final Circle2d second = new Circle2d(new Vector2d(2, 0), 2);
		assertEquals(2, circle.intersections(second).thirdOption().get().size());
		assertTrue(circle.intersections(second).thirdOption().get().stream().allMatch(second::contains));
		assertTrue(circle.intersections(new Circle2d(new Vector2d(4, 0), 2)).secondOption().isPresent());
		assertTrue(circle.intersections(circle).fourthOption().isPresent());
		assertTrue(ellipse.intersections(circle).thirdOption().isPresent());

		final Disk2d disk = new Disk2d(new Vector2d(), 2);
		assertTrue(disk.contains(disk.at(1, 0.5)));
		assertTrue(disk.intersections(new Line2d(new Vector2d(0, 2), new Vector2d(1, 0))).secondOption().isPresent());
		assertTrue(disk.intersections(horizontal).thirdOption().isPresent());
		assertThrows(IllegalArgumentException.class, () -> disk.at(0, 2));
	}

	@Test
	void spatialEquationsDistinguishIsolatedPointsAndTypedSections() {
		final Plane3dc xy = new Plane3d(new Vector3d(), new Vector3d(0, 0, 2));
		final Plane3dc yz = new Plane3d(new Vector3d(1, 0, 0), new Vector3d(2, 0, 0));
		final Vertex3d common = xy.intersectionLine(yz).get().at(2);
		assertTrue(xy.contains(common));
		assertTrue(yz.contains(common));
		assertTrue(xy.contains(xy.at(3, -1)));
		assertTrue(xy.intersections(xy).thirdOption().isPresent());

		final Sphere3d sphere = new Sphere3d(new Vector3d(), 2);
		final Ray3d ray = new Ray3d(new Vector3d(), new Vector3d(0, 0, 2));
		assertEquals(0, new Vector3d(0, 0, 2).distance(sphere.intersections(ray).secondOption().get()), 1e-8);
		assertTrue(sphere.contains(sphere.at(0.2, 0.7)));
		final Circle3d section = sphere.intersectionCircle(yz).get();
		assertEquals(Math.sqrt(3), section.radius(), 1e-10);
		assertTrue(sphere.contains(section.at(1)));
		assertTrue(yz.contains(section.at(1)));

		final Sphere3d intersectingSphere = new Sphere3d(new Vector3d(2, 0, 0), 2);
		final Vertex3d sphereSectionPoint = sphere.intersectionCircle(intersectingSphere).get().at(1);
		assertTrue(sphere.contains(sphereSectionPoint));
		assertTrue(intersectingSphere.contains(sphereSectionPoint));
		final Plane3d tangent = new Plane3d(new Vector3d(2, 0, 0), new Vector3d(1, 0, 0));
		assertTrue(sphere.intersections(tangent).secondOption().isPresent());
		assertFalse(sphere.intersectionCircle(tangent).isPresent());
		assertTrue(sphere.intersections(new Sphere3d(new Vector3d(4, 0, 0), 2)).secondOption().isPresent());

		final Disk3d disk = new Disk3d(new Vector3d(), new Vector3d(0, 0, 1), 2);
		assertEquals(0, new Vector3d().distance(ray.intersections(disk).secondOption().get()), 1e-8);
		assertTrue(disk.intersections(yz).thirdOption().isPresent());
		final Ellipse3d vertical = new Ellipse3d(new Vector3d(), new Vector3d(0, 1, 0), new Vector3d(1, 0, 0), 2, 3);
		assertEquals(2, xy.intersections(vertical).thirdOption().get().size());
		assertEquals(2, disk.intersections(vertical).thirdOption().get().size());
		assertFalse(vertical.contains(new Vector3d(2, 1, 0)));
	}

	@Test
	void floatPrimitivesUseTheSameEquationsAndDomains() {
		final Line2f xAxis = new Line2f(new Vector2f(), new Vector2f(1, 0));
		final Ray2f right = new Ray2f(new Vector2f(), new Vector2f(1, 0));
		final Segment2f span = new Segment2f(new Vector2f(-1, 0), new Vector2f(1, 0));
		final Circle2f circle = new Circle2f(new Vector2f(), 1);
		final Ellipse2f ellipse = new Ellipse2f(new Vector2f(), new Vector2f(1, 1), 2, 1);
		final Disk2f disk = new Disk2f(new Vector2f(), 1);
		assertEquals(2, span.intersections(circle).thirdOption().get().size());
		assertTrue(right.intersections(circle).secondOption().isPresent());
		assertEquals(2, xAxis.intersections(ellipse).thirdOption().get().size());
		assertTrue(disk.contains(disk.at(1, 0.5f)));

		final Plane3fc plane = new Plane3f(new Vector3f(), new Vector3f(0, 0, 1));
		final Line3f line = new Line3f(new Vector3f(), new Vector3f(0, 0, 1));
		final Ray3f away = new Ray3f(new Vector3f(0, 0, 1), new Vector3f(0, 0, 1));
		final Segment3f across = new Segment3f(new Vector3f(0, 0, -1), new Vector3f(0, 0, 1));
		final Sphere3f sphere = new Sphere3f(new Vector3f(), 1);
		final Circle3f section = sphere.intersectionCircle(plane).get();
		final Ellipse3f ellipse3 = new Ellipse3f(new Vector3f(), new Vector3f(0, 1, 0), new Vector3f(1, 0, 0), 1, 2);
		final Disk3f disk3 = new Disk3f(new Vector3f(), new Vector3f(0, 0, 1), 1);
		assertEquals(2, line.intersections(sphere).thirdOption().get().size());
		assertTrue(away.intersections(plane).firstOption().isPresent());
		assertTrue(across.intersections(disk3).secondOption().isPresent());
		assertEquals(2, section.intersections(ellipse3).thirdOption().get().size());
		assertTrue(plane.contains(section.at(0.4f)));
	}

	@Test
	void primitiveCoordinatesAreCopiedAndValidationLeavesStateIntact() {
		final Vector3f origin = new Vector3f(1, 2, 3);
		final Plane3f plane = new Plane3f(origin, new Vector3f(0, 0, 2));
		origin.zero();
		((Vertex3f) plane.origin()).zero();
		assertEquals(0, new Vector3f(1, 2, 3).distance(plane.origin()), 1e-8);
		assertThrows(IllegalArgumentException.class, () -> plane.set(origin, new Vector3f()));
		assertEquals(0, new Vector3f(1, 2, 3).distance(plane.origin()), 1e-8);
		assertThrows(IllegalArgumentException.class, () -> new Sphere3d(new Vector3d(), Double.NaN));
		assertThrows(IllegalArgumentException.class,
				() -> new Ellipse3d(new Vector3d(), new Vector3d(0, 0, 1), new Vector3d(0, 0, 1), 1, 1));
	}

	@Test
	void solverHandlesLinearTangentAndIllConditionedQuadratics() {
		assertEquals(2, PolynomialSolver.quadratic(0, 2, -4, 1e-10)[0]);
		assertEquals(0, PolynomialSolver.quadratic(1, 0, 1, 1e-10).length);
		assertEquals(1, PolynomialSolver.quadratic(1, -2, 1, 1e-10).length);
		final double[] roots = PolynomialSolver.quadratic(1, -1e8, 1, 1e-10);
		assertEquals(2, roots.length);
		assertEquals(1e-8, roots[0], 1e-18);
		assertEquals(1e8, roots[1], 1e-7);
	}
}
