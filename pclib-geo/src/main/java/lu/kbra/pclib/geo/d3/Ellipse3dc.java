package lu.kbra.pclib.geo.d3;

public interface Ellipse3dc extends Conic3dc {

	@Override
	default boolean filled() {
		return false;
	}

	default Vertex3d at(final double angle) {
		return this.boundaryAt(angle);
	}
}
