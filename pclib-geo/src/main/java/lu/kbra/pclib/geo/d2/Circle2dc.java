package lu.kbra.pclib.geo.d2;

public interface Circle2dc extends Conic2dc {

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
		return false;
	}

	default Vertex2d at(final double angle) {
		return this.boundaryAt(angle);
	}
}
