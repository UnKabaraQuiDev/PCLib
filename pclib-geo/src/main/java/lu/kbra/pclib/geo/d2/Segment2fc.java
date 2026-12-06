package lu.kbra.pclib.geo.d2;

public interface Segment2fc extends Linear2fc {

	default Vertex2fc end() {
		return this.at(1);
	}
}
