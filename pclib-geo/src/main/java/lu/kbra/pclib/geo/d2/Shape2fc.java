package lu.kbra.pclib.geo.d2;

import org.joml.Vector2fc;

import lu.kbra.pclib.geo.equation.ParametricEquation;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;

public interface Shape2fc {

	boolean contains(Vector2fc point);

	/** The vector-valued parameterization of this geometry. */
	ParametricEquation equation();

	/** Returns a fresh array containing the current immutable parameterization. */
	default ParametricEquation[] equations() {
		return new ParametricEquation[] { this.equation() };
	}

	default Result2<None, Vertex2f> intersections(final Vertex2fc point) {
		return this.contains(point) ? Result2.second(new Vertex2f(point)) : Result2.first(None.INSTANCE);
	}
}
