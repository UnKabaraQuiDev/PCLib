package lu.kbra.pclib.geo.d2;

public interface Ellipse2dc extends Conic2dc {

	@Override
	default boolean filled() {
		return false;
	}

	default Vertex2d at(final double angle) {
		return this.boundaryAt(angle);
	}
}
