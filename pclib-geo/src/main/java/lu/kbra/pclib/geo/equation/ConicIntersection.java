package lu.kbra.pclib.geo.equation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.joml.Vector3d;

/** Isolated roots of a conic intersection, or an identity along the entire boundary. */
public final class ConicIntersection {

	private final boolean coincident;
	private final List<Vector3d> points;

	ConicIntersection(final boolean coincident, final List<Vector3d> points) {
		this.coincident = coincident;
		this.points = ConicIntersection.copyPoints(points);
	}

	public boolean isCoincident() {
		return this.coincident;
	}

	/** Returns independent coordinate values for the isolated intersections. */
	public List<Vector3d> points() {
		return ConicIntersection.copyPoints(this.points);
	}

	private static List<Vector3d> copyPoints(final List<Vector3d> points) {
		final List<Vector3d> copies = new ArrayList<>(points.size());
		for (final Vector3d point : points) {
			copies.add(new Vector3d(point));
		}
		return Collections.unmodifiableList(copies);
	}

}
