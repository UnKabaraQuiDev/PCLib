package lu.kbra.pclib.geo.d2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Supplier;

import org.joml.Vector2fc;
import org.joml.Vector3dc;

import lu.kbra.pclib.geo.equation.ConicIntersection;
import lu.kbra.pclib.geo.equation.LinearIntersection;
import lu.kbra.pclib.geo.equation.LinearIntersection.Kind;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result3;
import lu.kbra.pclib.geo.result.Result4;

/** Converts equation results to the tuple alternatives selected by an overload. */
final class IntersectionResults2f {

	private IntersectionResults2f() {
	}

	static Result3<None, Vertex2f, List<Vertex2f>> points(final List<? extends Vector3dc> points) {
		if (points.isEmpty()) {
			return Result3.first(None.INSTANCE);
		}
		if (points.size() == 1) {
			return Result3.second(Coordinates2f.lower(points.get(0)));
		}
		final List<Vertex2f> vertices = new ArrayList<>(points.size());
		for (final Vector3dc point : points) {
			vertices.add(Coordinates2f.lower(point));
		}
		return Result3.third(Collections.unmodifiableList(vertices));
	}

	static <T> Result4<None, Vertex2f, List<Vertex2f>, T> conic(final ConicIntersection result, final Supplier<T> coincident) {
		return result.isCoincident() ? Result4.fourth(coincident.get())
				: IntersectionResults2f.points(result.points()).fold(Result4::first, Result4::second, Result4::third);
	}

	static <T> Result3<None, Vertex2f, T>
			linear(final LinearIntersection result, final Kind overlap, final BiFunction<Vector2fc, Vector2fc, T> construct) {
		final Kind kind = result.kind();
		if (kind == Kind.NONE) {
			return Result3.first(None.INSTANCE);
		}
		final Vertex2f origin = Coordinates2f.lower(result.origin());
		if (kind == Kind.POINT) {
			return Result3.second(origin);
		}
		if (kind != overlap) {
			throw new IllegalStateException("Expected " + overlap + " but got " + kind);
		}
		final Vector3dc extent = kind == Kind.SEGMENT ? result.end() : result.direction();
		return Result3.third(construct.apply(origin, Coordinates2f.lower(extent)));
	}
}
