package lu.kbra.pclib.geo.d2;

public interface Disk2fc extends Conic2fc {

	float radius();

	@Override
	default float radiusU() {
		return this.radius();
	}

	@Override
	default float radiusV() {
		return this.radius();
	}

	@Override
	default boolean filled() {
		return true;
	}

	/** The radial parameter ranges from zero at the center to one at the boundary. */
	default Vertex2f at(final float angle, final float radial) {
		if (!(radial >= 0 && radial <= 1)) {
			throw new IllegalArgumentException("Radial parameter must be in [0, 1]");
		}
		return new Vertex2f(this.center())
				.fma((float) (radial * this.radius() * Math.cos(angle)), this.axisU())
				.fma((float) (radial * this.radius() * Math.sin(angle)), this.axisV());
	}
}
