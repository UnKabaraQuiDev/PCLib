package lu.kbra.pclib.geo.d3;

public interface Circle3fc extends Conic3fc {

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
		return false;
	}

	default Vertex3f at(final float angle) {
		return this.boundaryAt(angle);
	}
}
