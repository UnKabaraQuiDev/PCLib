package lu.kbra.pclib.geo.d3;

import org.joml.Vector3fc;

import lu.kbra.pclib.geo.equation.ParametricEquation;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;

public interface Shape3fc {

	boolean contains(Vector3fc point);

	/** The vector-valued parameterization of this geometry. */
	ParametricEquation equation();

	/** Returns a fresh array containing the current immutable parameterization. */
	default ParametricEquation[] equations() {
		return new ParametricEquation[] { this.equation() };
	}

	default Result2<None, Vertex3f> intersections(final Vertex3fc point) {
		return this.contains(point) ? Result2.second(new Vertex3f(point)) : Result2.first(None.INSTANCE);
	}
}
