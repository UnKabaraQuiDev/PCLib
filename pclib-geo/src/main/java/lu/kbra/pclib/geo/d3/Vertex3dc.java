package lu.kbra.pclib.geo.d3;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.equation.PointEquation;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;

public interface Vertex3dc extends Vector3dc, Shape3dc {

	@Override
	default PointEquation equation() {
		return new PointEquation(3, this.x(), this.y(), this.z());
	}

	@Override
	default boolean contains(final Vector3dc point) {
		return this.distance(point) <= Coordinates3d.EPSILON;
	}

	default Vertex3d sub(final Vector3dc other, final Vertex3d destination) {
		this.sub(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d sub(final Vector3fc other, final Vertex3d destination) {
		this.sub(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d sub(final double x, final double y, final double z, final Vertex3d destination) {
		this.sub(x, y, z, (Vector3d) destination);
		return destination;
	}

	default Vertex3d add(final Vector3dc other, final Vertex3d destination) {
		this.add(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d add(final Vector3fc other, final Vertex3d destination) {
		this.add(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d add(final double x, final double y, final double z, final Vertex3d destination) {
		this.add(x, y, z, (Vector3d) destination);
		return destination;
	}

	default Vertex3d fma(final Vector3dc other, final Vector3dc second, final Vertex3d destination) {
		this.fma(other, second, (Vector3d) destination);
		return destination;
	}

	default Vertex3d fma(final double value, final Vector3dc other, final Vertex3d destination) {
		this.fma(value, other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d fma(final Vector3dc other, final Vector3fc second, final Vertex3d destination) {
		this.fma(other, second, (Vector3d) destination);
		return destination;
	}

	default Vertex3d fma(final Vector3fc other, final Vector3fc second, final Vertex3d destination) {
		this.fma(other, second, (Vector3d) destination);
		return destination;
	}

	default Vertex3d fma(final double value, final Vector3fc other, final Vertex3d destination) {
		this.fma(value, other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d mulAdd(final Vector3dc other, final Vector3dc second, final Vertex3d destination) {
		this.mulAdd(other, second, (Vector3d) destination);
		return destination;
	}

	default Vertex3d mulAdd(final double value, final Vector3dc other, final Vertex3d destination) {
		this.mulAdd(value, other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d mulAdd(final Vector3fc other, final Vector3dc second, final Vertex3d destination) {
		this.mulAdd(other, second, (Vector3d) destination);
		return destination;
	}

	default Vertex3d mul(final Vector3fc other, final Vertex3d destination) {
		this.mul(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d mul(final Vector3dc other, final Vertex3d destination) {
		this.mul(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d div(final Vector3fc other, final Vertex3d destination) {
		this.div(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d div(final Vector3dc other, final Vertex3d destination) {
		this.div(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d mul(final double value, final Vertex3d destination) {
		this.mul(value, (Vector3d) destination);
		return destination;
	}

	default Vertex3d mul(final double x, final double y, final double z, final Vertex3d destination) {
		this.mul(x, y, z, (Vector3d) destination);
		return destination;
	}

	default Vertex3d
			rotateAxis(final double value, final double value2, final double value3, final double value4, final Vertex3d destination) {
		this.rotateAxis(value, value2, value3, value4, (Vector3d) destination);
		return destination;
	}

	default Vertex3d rotateX(final double value, final Vertex3d destination) {
		this.rotateX(value, (Vector3d) destination);
		return destination;
	}

	default Vertex3d rotateY(final double value, final Vertex3d destination) {
		this.rotateY(value, (Vector3d) destination);
		return destination;
	}

	default Vertex3d rotateZ(final double value, final Vertex3d destination) {
		this.rotateZ(value, (Vector3d) destination);
		return destination;
	}

	default Vertex3d div(final double value, final Vertex3d destination) {
		this.div(value, (Vector3d) destination);
		return destination;
	}

	default Vertex3d div(final double x, final double y, final double z, final Vertex3d destination) {
		this.div(x, y, z, (Vector3d) destination);
		return destination;
	}

	default Vertex3d normalize(final Vertex3d destination) {
		this.normalize((Vector3d) destination);
		return destination;
	}

	default Vertex3d normalize(final double value, final Vertex3d destination) {
		this.normalize(value, (Vector3d) destination);
		return destination;
	}

	default Vertex3d cross(final Vector3dc other, final Vertex3d destination) {
		this.cross(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d cross(final double x, final double y, final double z, final Vertex3d destination) {
		this.cross(x, y, z, (Vector3d) destination);
		return destination;
	}

	default Vertex3d min(final Vector3dc other, final Vertex3d destination) {
		this.min(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d max(final Vector3dc other, final Vertex3d destination) {
		this.max(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d negate(final Vertex3d destination) {
		this.negate((Vector3d) destination);
		return destination;
	}

	default Vertex3d absolute(final Vertex3d destination) {
		this.absolute((Vector3d) destination);
		return destination;
	}

	default Vertex3d reflect(final Vector3dc other, final Vertex3d destination) {
		this.reflect(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d reflect(final double x, final double y, final double z, final Vertex3d destination) {
		this.reflect(x, y, z, (Vector3d) destination);
		return destination;
	}

	default Vertex3d half(final Vector3dc other, final Vertex3d destination) {
		this.half(other, (Vector3d) destination);
		return destination;
	}

	default Vertex3d half(final double x, final double y, final double z, final Vertex3d destination) {
		this.half(x, y, z, (Vector3d) destination);
		return destination;
	}

	default Vertex3d smoothStep(final Vector3dc other, final double value, final Vertex3d destination) {
		this.smoothStep(other, value, (Vector3d) destination);
		return destination;
	}

	default Vertex3d
			hermite(final Vector3dc other, final Vector3dc second, final Vector3dc third, final double value, final Vertex3d destination) {
		this.hermite(other, second, third, value, (Vector3d) destination);
		return destination;
	}

	default Vertex3d lerp(final Vector3dc other, final double value, final Vertex3d destination) {
		this.lerp(other, value, (Vector3d) destination);
		return destination;
	}

	default Vertex3d floor(final Vertex3d destination) {
		this.floor((Vector3d) destination);
		return destination;
	}

	default Vertex3d ceil(final Vertex3d destination) {
		this.ceil((Vector3d) destination);
		return destination;
	}

	default Vertex3d round(final Vertex3d destination) {
		this.round((Vector3d) destination);
		return destination;
	}

	default Result2<None, Vertex3d> intersections(final Shape3dc other) {
		return other.intersections(this);
	}

	/** Returns the closest point on the plane. */
	default Vertex3d projected(final Plane3dc plane) {
		return Coordinates3d.lower(plane.equation().project(this));
	}
}
