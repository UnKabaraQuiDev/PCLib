package lu.kbra.pclib.geo.d2;

import org.joml.Vector2dc;

import lu.kbra.pclib.geo.equation.ParametricEquation;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;

public interface Shape2dc {

	boolean contains(Vector2dc point);

	/** The vector-valued parameterization of this geometry. */
	ParametricEquation equation();

	/** Returns a fresh array containing the current immutable parameterization. */
	default ParametricEquation[] equations() {
		return new ParametricEquation[] { this.equation() };
	}

	default Result2<None, Vertex2d> intersections(final Vertex2dc point) {
		return this.contains(point) ? Result2.second(new Vertex2d(point)) : Result2.first(None.INSTANCE);
	}
}
