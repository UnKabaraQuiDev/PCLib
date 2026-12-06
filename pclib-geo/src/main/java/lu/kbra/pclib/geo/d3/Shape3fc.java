package lu.kbra.pclib.geo.d3;

import org.joml.Vector3fc;

import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;

public interface Shape3fc {

	boolean contains(Vector3fc point);

	default Result2<None, Vertex3f> intersections(final Vertex3fc point) {
		return this.contains(point) ? Result2.second(new Vertex3f(point)) : Result2.first(None.INSTANCE);
	}
}
