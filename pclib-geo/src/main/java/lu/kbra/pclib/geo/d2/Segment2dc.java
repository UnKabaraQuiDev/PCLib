package lu.kbra.pclib.geo.d2;

public interface Segment2dc extends Linear2dc {

	default Vertex2dc end() {
		return this.at(1);
	}
}
