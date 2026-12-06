package lu.kbra.pclib.geo.d2;

import org.joml.Vector2d;
import org.joml.Vector2dc;
import org.joml.Vector2fc;

import lu.kbra.pclib.geo.equation.PointEquation;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;

public interface Vertex2dc extends Vector2dc, Shape2dc {

	@Override
	default PointEquation equation() {
		return new PointEquation(2, this.x(), this.y(), 0);
	}

	@Override
	default boolean contains(final Vector2dc point) {
		return this.distance(point) <= Coordinates2d.EPSILON;
	}

	default Vertex2d sub(final double x, final double y, final Vertex2d destination) {
		this.sub(x, y, (Vector2d) destination);
		return destination;
	}

	default Vertex2d sub(final Vector2dc other, final Vertex2d destination) {
		this.sub(other, (Vector2d) destination);
		return destination;
	}

	default Vertex2d sub(final Vector2fc other, final Vertex2d destination) {
		this.sub(other, (Vector2d) destination);
		return destination;
	}

	default Vertex2d mul(final double value, final Vertex2d destination) {
		this.mul(value, (Vector2d) destination);
		return destination;
	}

	default Vertex2d mul(final double x, final double y, final Vertex2d destination) {
		this.mul(x, y, (Vector2d) destination);
		return destination;
	}

	default Vertex2d mul(final Vector2dc other, final Vertex2d destination) {
		this.mul(other, (Vector2d) destination);
		return destination;
	}

	default Vertex2d div(final double value, final Vertex2d destination) {
		this.div(value, (Vector2d) destination);
		return destination;
	}

	default Vertex2d div(final double x, final double y, final Vertex2d destination) {
		this.div(x, y, (Vector2d) destination);
		return destination;
	}

	default Vertex2d div(final Vector2fc other, final Vertex2d destination) {
		this.div(other, (Vector2d) destination);
		return destination;
	}

	default Vertex2d div(final Vector2dc other, final Vertex2d destination) {
		this.div(other, (Vector2d) destination);
		return destination;
	}

	default Vertex2d normalize(final Vertex2d destination) {
		this.normalize((Vector2d) destination);
		return destination;
	}

	default Vertex2d normalize(final double value, final Vertex2d destination) {
		this.normalize(value, (Vector2d) destination);
		return destination;
	}

	default Vertex2d add(final double x, final double y, final Vertex2d destination) {
		this.add(x, y, (Vector2d) destination);
		return destination;
	}

	default Vertex2d add(final Vector2dc other, final Vertex2d destination) {
		this.add(other, (Vector2d) destination);
		return destination;
	}

	default Vertex2d add(final Vector2fc other, final Vertex2d destination) {
		this.add(other, (Vector2d) destination);
		return destination;
	}

	default Vertex2d negate(final Vertex2d destination) {
		this.negate((Vector2d) destination);
		return destination;
	}

	default Vertex2d lerp(final Vector2dc other, final double value, final Vertex2d destination) {
		this.lerp(other, value, (Vector2d) destination);
		return destination;
	}

	default Vertex2d fma(final Vector2dc other, final Vector2dc second, final Vertex2d destination) {
		this.fma(other, second, (Vector2d) destination);
		return destination;
	}

	default Vertex2d fma(final double value, final Vector2dc other, final Vertex2d destination) {
		this.fma(value, other, (Vector2d) destination);
		return destination;
	}

	default Vertex2d min(final Vector2dc other, final Vertex2d destination) {
		this.min(other, (Vector2d) destination);
		return destination;
	}

	default Vertex2d max(final Vector2dc other, final Vertex2d destination) {
		this.max(other, (Vector2d) destination);
		return destination;
	}

	default Vertex2d floor(final Vertex2d destination) {
		this.floor((Vector2d) destination);
		return destination;
	}

	default Vertex2d ceil(final Vertex2d destination) {
		this.ceil((Vector2d) destination);
		return destination;
	}

	default Vertex2d round(final Vertex2d destination) {
		this.round((Vector2d) destination);
		return destination;
	}

	default Vertex2d absolute(final Vertex2d destination) {
		this.absolute((Vector2d) destination);
		return destination;
	}

	default Result2<None, Vertex2d> intersections(final Shape2dc other) {
		return other.intersections(this);
	}
}
