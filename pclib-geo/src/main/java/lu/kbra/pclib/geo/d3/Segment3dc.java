package lu.kbra.pclib.geo.d3;

public interface Segment3dc extends Linear3dc {

	default Vertex3dc end() {
		return this.at(1);
	}
}
