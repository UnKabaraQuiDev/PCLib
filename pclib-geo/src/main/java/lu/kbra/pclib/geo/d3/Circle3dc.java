package lu.kbra.pclib.geo.d3;

public interface Circle3dc extends Conic3dc {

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

	default Vertex3d at(final double angle) {
		return this.boundaryAt(angle);
	}
}
