package lu.kbra.pclib.geo.d2;

import org.joml.Vector2f;
import org.joml.Vector2fc;

import lu.kbra.pclib.geo.equation.PointEquation;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;

public interface Vertex2fc extends Vector2fc, Shape2fc {

	@Override
	default PointEquation equation() {
		return new PointEquation(2, this.x(), this.y(), 0);
	}

	@Override
	default boolean contains(final Vector2fc point) {
		return this.distance(point) <= Coordinates2f.EPSILON;
	}

	default Vertex2f sub(final Vector2fc other, final Vertex2f destination) {
		this.sub(other, (Vector2f) destination);
		return destination;
	}

	default Vertex2f sub(final float x, final float y, final Vertex2f destination) {
		this.sub(x, y, (Vector2f) destination);
		return destination;
	}

	default Vertex2f normalize(final Vertex2f destination) {
		this.normalize((Vector2f) destination);
		return destination;
	}

	default Vertex2f normalize(final float value, final Vertex2f destination) {
		this.normalize(value, (Vector2f) destination);
		return destination;
	}

	default Vertex2f add(final Vector2fc other, final Vertex2f destination) {
		this.add(other, (Vector2f) destination);
		return destination;
	}

	default Vertex2f add(final float x, final float y, final Vertex2f destination) {
		this.add(x, y, (Vector2f) destination);
		return destination;
	}

	default Vertex2f negate(final Vertex2f destination) {
		this.negate((Vector2f) destination);
		return destination;
	}

	default Vertex2f mul(final float value, final Vertex2f destination) {
		this.mul(value, (Vector2f) destination);
		return destination;
	}

	default Vertex2f mul(final float x, final float y, final Vertex2f destination) {
		this.mul(x, y, (Vector2f) destination);
		return destination;
	}

	default Vertex2f mul(final Vector2fc other, final Vertex2f destination) {
		this.mul(other, (Vector2f) destination);
		return destination;
	}

	default Vertex2f div(final float value, final Vertex2f destination) {
		this.div(value, (Vector2f) destination);
		return destination;
	}

	default Vertex2f div(final Vector2fc other, final Vertex2f destination) {
		this.div(other, (Vector2f) destination);
		return destination;
	}

	default Vertex2f div(final float x, final float y, final Vertex2f destination) {
		this.div(x, y, (Vector2f) destination);
		return destination;
	}

	default Vertex2f lerp(final Vector2fc other, final float value, final Vertex2f destination) {
		this.lerp(other, value, (Vector2f) destination);
		return destination;
	}

	default Vertex2f fma(final Vector2fc other, final Vector2fc second, final Vertex2f destination) {
		this.fma(other, second, (Vector2f) destination);
		return destination;
	}

	default Vertex2f fma(final float value, final Vector2fc other, final Vertex2f destination) {
		this.fma(value, other, (Vector2f) destination);
		return destination;
	}

	default Vertex2f min(final Vector2fc other, final Vertex2f destination) {
		this.min(other, (Vector2f) destination);
		return destination;
	}

	default Vertex2f max(final Vector2fc other, final Vertex2f destination) {
		this.max(other, (Vector2f) destination);
		return destination;
	}

	default Vertex2f floor(final Vertex2f destination) {
		this.floor((Vector2f) destination);
		return destination;
	}

	default Vertex2f ceil(final Vertex2f destination) {
		this.ceil((Vector2f) destination);
		return destination;
	}

	default Vertex2f round(final Vertex2f destination) {
		this.round((Vector2f) destination);
		return destination;
	}

	default Vertex2f absolute(final Vertex2f destination) {
		this.absolute((Vector2f) destination);
		return destination;
	}

	default Result2<None, Vertex2f> intersections(final Shape2fc other) {
		return other.intersections(this);
	}
}
