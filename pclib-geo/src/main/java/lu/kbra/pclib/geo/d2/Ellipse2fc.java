package lu.kbra.pclib.geo.d2;

public interface Ellipse2fc extends Conic2fc {

	@Override
	default boolean filled() {
		return false;
	}

	default Vertex2f at(final float angle) {
		return this.boundaryAt(angle);
	}
}
