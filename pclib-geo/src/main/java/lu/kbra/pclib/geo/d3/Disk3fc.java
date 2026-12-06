package lu.kbra.pclib.geo.d3;

public interface Disk3fc extends Conic3fc {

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
	default Vertex3f at(final float angle, final float radial) {
		if (!(radial >= 0 && radial <= 1)) {
			throw new IllegalArgumentException("Radial parameter must be in [0, 1]");
		}
		return new Vertex3f(this.center())
				.fma((float) (radial * this.radius() * Math.cos(angle)), this.axisU())
				.fma((float) (radial * this.radius() * Math.sin(angle)), this.axisV());
	}
}
