package lu.kbra.pclib.geo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.joml.Vector2d;
import org.joml.Vector2f;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import lu.kbra.pclib.geo.d2.Circle2f;
import lu.kbra.pclib.geo.d2.Ellipse2d;
import lu.kbra.pclib.geo.d2.Line2d;
import lu.kbra.pclib.geo.d2.Line2f;
import lu.kbra.pclib.geo.d2.Vertex2d;
import lu.kbra.pclib.geo.d3.Circle3d;
import lu.kbra.pclib.geo.d3.Line3d;
import lu.kbra.pclib.geo.d3.Sphere3d;
import lu.kbra.pclib.geo.d3.Vertex3d;

class GeometryScaleTest {

	@Test
	void quadraticIntersectionsAtLargeAndSmallScales() {
		for (final double radius : new double[] { 1e-170, 1e170 }) {
			final Sphere3d sphere = new Sphere3d(new Vector3d(), radius);
			final Line3d spatial = new Line3d(new Vector3d(), new Vector3d(1, 0, 0));
			final List<Vertex3d> spatialPoints = spatial.intersections(sphere).thirdOption().get();
			assertEquals(2, spatialPoints.size());
			assertEquals(-1, spatialPoints.get(0).x() / radius, 1e-10);
			assertEquals(1, spatialPoints.get(1).x() / radius, 1e-10);
			assertTrue(spatialPoints.stream().allMatch(sphere::contains));

			final Ellipse2d ellipse = new Ellipse2d(new Vector2d(), new Vector2d(1, 0), radius, 2 * radius);
			final Line2d planar = new Line2d(new Vector2d(), new Vector2d(1, 0));
			final List<Vertex2d> planarPoints = planar.intersections(ellipse).thirdOption().get();
			assertEquals(2, planarPoints.size());
			assertEquals(-1, planarPoints.get(0).x() / radius, 1e-10);
			assertEquals(1, planarPoints.get(1).x() / radius, 1e-10);
		}
	}

	@Test
	void floatTangencyToleratesAnUlpButSeparatesAClearMiss() {
		final Circle2f circle = new Circle2f(new Vector2f(), 1);
		final Line2f roundedTangent = new Line2f(new Vector2f(0, Math.nextUp(1f)), new Vector2f(1, 0));
		final Line2f miss = new Line2f(new Vector2f(0, 1.001f), new Vector2f(1, 0));
		assertTrue(circle.intersections(roundedTangent).secondOption().isPresent());
		assertTrue(circle.intersections(miss).firstOption().isPresent());
	}

	@Test
	void sphereSectionsRemainFiniteWhenTheSumOfRadiiWouldOverflow() {
		final Sphere3d first = new Sphere3d(new Vector3d(), 1e308);
		final Sphere3d second = new Sphere3d(new Vector3d(1e308, 0, 0), 1e308);
		final Circle3d section = first.intersections(second).thirdOption().get();
		assertEquals(0.5, section.center().x() / 1e308, 1e-10);
		assertEquals(Math.sqrt(0.75), section.radius() / 1e308, 1e-10);
		assertTrue(first.contains(section.at(0.4)));
		assertTrue(second.contains(section.at(0.4)));
	}

}
