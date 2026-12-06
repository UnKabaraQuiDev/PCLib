package lu.kbra.pclib.geo.equation;

import org.joml.Vector3dc;

/** An immutable, vector-valued parameterization in two or three Cartesian coordinates. */
public interface ParametricEquation {

	int dimensions();

	int parameterCount();

	default double minParameter(final int index) {
		this.checkParameterIndex(index);
		return Double.NEGATIVE_INFINITY;
	}

	default double maxParameter(final int index) {
		this.checkParameterIndex(index);
		return Double.POSITIVE_INFINITY;
	}

	/** Evaluates the parameterization and returns a fresh coordinate array. */
	double[] evaluate(double... parameters);

	default void checkParameterIndex(final int index) {
		if (index < 0 || index >= this.parameterCount()) {
			throw new IndexOutOfBoundsException("Parameter index " + index);
		}
	}

	default void checkParameterCount(final int count) {
		if (count != this.parameterCount()) {
			throw new IllegalArgumentException("Expected " + this.parameterCount() + " parameters");
		}
	}

	static double[] coordinates(final Vector3dc point, final int dimensions) {
		return dimensions == 2 ? new double[] { point.x(), point.y() } : new double[] { point.x(), point.y(), point.z() };
	}
}
