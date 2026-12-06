package lu.kbra.pclib.geo.d3;

import org.joml.Vector3dc;

import lu.kbra.pclib.geo.equation.ParametricEquation;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;

public interface Shape3dc {

	boolean contains(Vector3dc point);

	/** The vector-valued parameterization of this geometry. */
	ParametricEquation equation();

	/** Returns a fresh array containing the current immutable parameterization. */
	default ParametricEquation[] equations() {
		return new ParametricEquation[] { this.equation() };
	}

	default Result2<None, Vertex3d> intersections(final Vertex3dc point) {
		return this.contains(point) ? Result2.second(new Vertex3d(point)) : Result2.first(None.INSTANCE);
	}
}
