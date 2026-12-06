package lu.kbra.pclib.geo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import lu.kbra.pclib.geo.d3.Circle3d;
import lu.kbra.pclib.geo.d3.Circle3f;
import lu.kbra.pclib.geo.d3.Sphere3d;
import lu.kbra.pclib.geo.d3.Sphere3f;
import lu.kbra.pclib.geo.d3.Vertex3d;

class SphereCircleIntersectionTest {

	@Test
	void reducesAnObliqueCircleToTwoCoplanarCircles() {
		final Sphere3d sphere = new Sphere3d(new Vector3d(1, 0, 0), 2);
		final Circle3d circle = new Circle3d(new Vector3d(1, 1, 1), new Vector3d(1, 0, 1), 1.5);
		final List<Vertex3d> points = sphere.intersections(circle).thirdOption().get();
		assertEquals(2, points.size());
		assertTrue(points.stream().allMatch(sphere::contains));
		assertTrue(points.stream().allMatch(circle::contains));
		assertEquals(2, circle.intersections(sphere).thirdOption().get().size());
	}

	@Test
	void handlesATangentPlaneADisjointPlaneAndACoincidentSection() {
		final Sphere3f sphere = new Sphere3f(new Vector3f(), 2);
		final Vector3f normal = new Vector3f(0, 0, 1);
		final Circle3f tangent = new Circle3f(new Vector3f(1, 0, 2), normal, 1);
		assertTrue(tangent.intersections(sphere).secondOption().isPresent());
		assertEquals(2, tangent.intersections(sphere).secondOption().get().z());
		assertTrue(new Circle3f(new Vector3f(0, 0, 3), normal, 2).intersections(sphere).firstOption().isPresent());
		assertTrue(new Circle3f(new Vector3f(0, 0, 2), normal, 2).intersections(sphere).firstOption().isPresent());
		assertTrue(new Circle3f(new Vector3f(), normal, 2).intersections(sphere).fourthOption().isPresent());
	}
}
