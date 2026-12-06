package lu.kbra.pclib.geo.d3;

import org.joml.Vector3dc;

import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;

public interface Shape3dc {

	boolean contains(Vector3dc point);

	default Result2<None, Vertex3d> intersections(final Vertex3dc point) {
		return this.contains(point) ? Result2.second(new Vertex3d(point)) : Result2.first(None.INSTANCE);
	}
}
