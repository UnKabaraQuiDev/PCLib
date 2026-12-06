package lu.kbra.pclib.geo.d3;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import lu.kbra.pclib.geo.equation.PointEquation;
import lu.kbra.pclib.geo.result.None;
import lu.kbra.pclib.geo.result.Result2;

public interface Vertex3fc extends Vector3fc, Shape3fc {

	@Override
	default PointEquation equation() {
		return new PointEquation(3, this.x(), this.y(), this.z());
	}

	@Override
	default boolean contains(final Vector3fc point) {
		return this.distance(point) <= Coordinates3f.EPSILON;
	}

	default Vertex3f sub(final Vector3fc other, final Vertex3f destination) {
		this.sub(other, (Vector3f) destination);
		return destination;
	}

	default Vertex3f sub(final float x, final float y, final float z, final Vertex3f destination) {
		this.sub(x, y, z, (Vector3f) destination);
		return destination;
	}

	default Vertex3f add(final Vector3fc other, final Vertex3f destination) {
		this.add(other, (Vector3f) destination);
		return destination;
	}

	default Vertex3f add(final float x, final float y, final float z, final Vertex3f destination) {
		this.add(x, y, z, (Vector3f) destination);
		return destination;
	}

	default Vertex3f fma(final Vector3fc other, final Vector3fc second, final Vertex3f destination) {
		this.fma(other, second, (Vector3f) destination);
		return destination;
	}

	default Vertex3f fma(final float value, final Vector3fc other, final Vertex3f destination) {
		this.fma(value, other, (Vector3f) destination);
		return destination;
	}

	default Vertex3f mulAdd(final Vector3fc other, final Vector3fc second, final Vertex3f destination) {
		this.mulAdd(other, second, (Vector3f) destination);
		return destination;
	}

	default Vertex3f mulAdd(final float value, final Vector3fc other, final Vertex3f destination) {
		this.mulAdd(value, other, (Vector3f) destination);
		return destination;
	}

	default Vertex3f mul(final Vector3fc other, final Vertex3f destination) {
		this.mul(other, (Vector3f) destination);
		return destination;
	}

	default Vertex3f div(final Vector3fc other, final Vertex3f destination) {
		this.div(other, (Vector3f) destination);
		return destination;
	}

	default Vertex3f mul(final float value, final Vertex3f destination) {
		this.mul(value, (Vector3f) destination);
		return destination;
	}

	default Vertex3f mul(final float x, final float y, final float z, final Vertex3f destination) {
		this.mul(x, y, z, (Vector3f) destination);
		return destination;
	}

	default Vertex3f div(final float value, final Vertex3f destination) {
		this.div(value, (Vector3f) destination);
		return destination;
	}

	default Vertex3f div(final float x, final float y, final float z, final Vertex3f destination) {
		this.div(x, y, z, (Vector3f) destination);
		return destination;
	}

	default Vertex3f rotateAxis(final float value, final float value2, final float value3, final float value4, final Vertex3f destination) {
		this.rotateAxis(value, value2, value3, value4, (Vector3f) destination);
		return destination;
	}

	default Vertex3f rotateX(final float value, final Vertex3f destination) {
		this.rotateX(value, (Vector3f) destination);
		return destination;
	}

	default Vertex3f rotateY(final float value, final Vertex3f destination) {
		this.rotateY(value, (Vector3f) destination);
		return destination;
	}

	default Vertex3f rotateZ(final float value, final Vertex3f destination) {
		this.rotateZ(value, (Vector3f) destination);
		return destination;
	}

	default Vertex3f normalize(final Vertex3f destination) {
		this.normalize((Vector3f) destination);
		return destination;
	}

	default Vertex3f normalize(final float value, final Vertex3f destination) {
		this.normalize(value, (Vector3f) destination);
		return destination;
	}

	default Vertex3f cross(final Vector3fc other, final Vertex3f destination) {
		this.cross(other, (Vector3f) destination);
		return destination;
	}

	default Vertex3f cross(final float x, final float y, final float z, final Vertex3f destination) {
		this.cross(x, y, z, (Vector3f) destination);
		return destination;
	}

	default Vertex3f min(final Vector3fc other, final Vertex3f destination) {
		this.min(other, (Vector3f) destination);
		return destination;
	}

	default Vertex3f max(final Vector3fc other, final Vertex3f destination) {
		this.max(other, (Vector3f) destination);
		return destination;
	}

	default Vertex3f negate(final Vertex3f destination) {
		this.negate((Vector3f) destination);
		return destination;
	}

	default Vertex3f absolute(final Vertex3f destination) {
		this.absolute((Vector3f) destination);
		return destination;
	}

	default Vertex3f reflect(final Vector3fc other, final Vertex3f destination) {
		this.reflect(other, (Vector3f) destination);
		return destination;
	}

	default Vertex3f reflect(final float x, final float y, final float z, final Vertex3f destination) {
		this.reflect(x, y, z, (Vector3f) destination);
		return destination;
	}

	default Vertex3f half(final Vector3fc other, final Vertex3f destination) {
		this.half(other, (Vector3f) destination);
		return destination;
	}

	default Vertex3f half(final float x, final float y, final float z, final Vertex3f destination) {
		this.half(x, y, z, (Vector3f) destination);
		return destination;
	}

	default Vertex3f smoothStep(final Vector3fc other, final float value, final Vertex3f destination) {
		this.smoothStep(other, value, (Vector3f) destination);
		return destination;
	}

	default Vertex3f
			hermite(final Vector3fc other, final Vector3fc second, final Vector3fc third, final float value, final Vertex3f destination) {
		this.hermite(other, second, third, value, (Vector3f) destination);
		return destination;
	}

	default Vertex3f lerp(final Vector3fc other, final float value, final Vertex3f destination) {
		this.lerp(other, value, (Vector3f) destination);
		return destination;
	}

	default Vertex3f floor(final Vertex3f destination) {
		this.floor((Vector3f) destination);
		return destination;
	}

	default Vertex3f ceil(final Vertex3f destination) {
		this.ceil((Vector3f) destination);
		return destination;
	}

	default Vertex3f round(final Vertex3f destination) {
		this.round((Vector3f) destination);
		return destination;
	}

	default Result2<None, Vertex3f> intersections(final Shape3fc other) {
		return other.intersections(this);
	}

	/** Returns the closest point on the plane. */
	default Vertex3f projected(final Plane3fc plane) {
		return Coordinates3f.lower(plane.equation().project(Coordinates3f.lift(this)));
	}
}
