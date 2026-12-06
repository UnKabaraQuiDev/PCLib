package lu.kbra.pclib.geo.equation;

/** An immutable zero-parameter equation. */
public final class PointEquation implements ParametricEquation {

	private final int dimensions;
	private final double x;
	private final double y;
	private final double z;

	public PointEquation(final int dimensions, final double x, final double y, final double z) {
		if (dimensions != 2 && dimensions != 3) {
			throw new IllegalArgumentException("Expected two or three coordinates");
		}
		this.dimensions = dimensions;
		this.x = x;
		this.y = y;
		this.z = z;
	}

	@Override
	public int dimensions() {
		return this.dimensions;
	}

	@Override
	public int parameterCount() {
		return 0;
	}

	@Override
	public double[] evaluate(final double... parameters) {
		this.checkParameterCount(parameters.length);
		return this.dimensions == 2 ? new double[] { this.x, this.y } : new double[] { this.x, this.y, this.z };
	}

	public boolean matches(final double x, final double y, final double z) {
		return Double.doubleToLongBits(this.x) == Double.doubleToLongBits(x)
				&& Double.doubleToLongBits(this.y) == Double.doubleToLongBits(y)
				&& Double.doubleToLongBits(this.z) == Double.doubleToLongBits(z);
	}
}
