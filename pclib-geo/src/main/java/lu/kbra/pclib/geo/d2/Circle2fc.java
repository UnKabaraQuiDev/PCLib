package lu.kbra.pclib.geo.d2;

public interface Circle2fc extends Conic2fc {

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

	default Vertex2f at(final float angle) {
		return this.boundaryAt(angle);
	}
}
