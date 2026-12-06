package lu.kbra.pclib.geo;

/**
 * Distance in coordinate units and angular tolerance as the sine of the angle between directions.
 */
public final class GeometryTolerance {

	public static final GeometryTolerance DOUBLE = new GeometryTolerance(1e-10, 1e-10);
	public static final GeometryTolerance FLOAT = new GeometryTolerance(1e-5, 1e-5);

	private final double distance;
	private final double angular;

	public GeometryTolerance(final double distance, final double angular) {
		if (!Double.isFinite(distance) || distance < 0 || !Double.isFinite(angular) || angular < 0 || angular >= 1) {
			throw new IllegalArgumentException("Distance must be finite and nonnegative; angular tolerance must be in [0, 1)");
		}
		this.distance = distance;
		this.angular = angular;
	}

	public double distance() {
		return this.distance;
	}

	public double angular() {
		return this.angular;
	}
}
