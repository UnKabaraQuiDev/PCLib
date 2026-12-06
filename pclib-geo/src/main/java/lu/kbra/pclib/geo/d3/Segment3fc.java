package lu.kbra.pclib.geo.d3;

public interface Segment3fc extends Linear3fc {

	default Vertex3fc end() {
		return this.at(1);
	}
}
