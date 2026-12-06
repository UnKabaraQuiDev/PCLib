package lu.kbra.pclib.geo.d2;

public interface Disk2dc extends Conic2dc {

	double radius();

	@Override
	default double radiusU() {
		return this.radius();
	}

	@Override
	default double radiusV() {
		return this.radius();
	}

	@Override
	default boolean filled() {
		return true;
	}

	/** The radial parameter ranges from zero at the center to one at the boundary. */
	default Vertex2d at(final double angle, final double radial) {
		if (!(radial >= 0 && radial <= 1)) {
			throw new IllegalArgumentException("Radial parameter must be in [0, 1]");
		}
		return new Vertex2d(this.center())
				.fma((radial * this.radius() * Math.cos(angle)), this.axisU())
				.fma((radial * this.radius() * Math.sin(angle)), this.axisV());
	}
}
