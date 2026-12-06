package lu.kbra.pclib.geo.d2;

import org.joml.Vector2fc;

import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;

public interface Shape2fc {

	boolean contains(Vector2fc point);

	default Result2<None, Vertex2f> intersections(final Vertex2fc point) {
		return this.contains(point) ? Result2.second(new Vertex2f(point)) : Result2.first(None.INSTANCE);
	}
}
