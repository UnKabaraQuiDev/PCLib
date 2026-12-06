package lu.kbra.pclib.geo.d3;

public interface Ellipse3fc extends Conic3fc {

	@Override
	default boolean filled() {
		return false;
	}

	default Vertex3f at(final float angle) {
		return this.boundaryAt(angle);
	}
}
