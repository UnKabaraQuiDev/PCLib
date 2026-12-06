package lu.kbra.pclib.geo.equation;

/** The common set of two planes. */
public final class PlaneIntersection {

	public enum Kind {
		NONE,
		LINE,
		COINCIDENT
	}

	static final PlaneIntersection NONE = new PlaneIntersection(Kind.NONE, null);
	static final PlaneIntersection COINCIDENT = new PlaneIntersection(Kind.COINCIDENT, null);

	private final Kind kind;
	private final ParametricLine line;

	private PlaneIntersection(final Kind kind, final ParametricLine line) {
		this.kind = kind;
		this.line = line;
	}

	static PlaneIntersection along(final ParametricLine line) {
		return new PlaneIntersection(Kind.LINE, line);
	}

	public Kind kind() {
		return this.kind;
	}

	public ParametricLine line() {
		if (this.kind != Kind.LINE) {
			throw new IllegalStateException("The planes do not intersect along a line");
		}
		return this.line;
	}
}
