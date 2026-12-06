package lu.kbra.pclib.geo.d3;

import org.joml.Vector2dc;
import org.joml.Vector2fc;
import org.joml.Vector2ic;
import org.joml.Vector3dc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector3ic;
import org.joml.Vector4dc;
import org.joml.Vector4fc;
import org.joml.Vector4ic;

import lu.kbra.pclib.geo.equation.PointEquation;

public class Vertex3f extends Vector3f implements Vertex3fc {

	private transient PointEquation cachedEquation;

	private static final long serialVersionUID = 1L;

	public Vertex3f() {
	}

	public Vertex3f(final Vector3fc point) {
		super(point);
	}

	public Vertex3f(final float x, final float y, final float z) {
		super(x, y, z);
	}

	@Override
	public Vertex3f clone() {
		return new Vertex3f(this);
	}

	@Override
	public Vertex3f set(final Vector4dc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f set(final Vector4fc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f set(final Vector4ic other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f set(final Vector3fc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f set(final Vector3dc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f set(final Vector3ic other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f set(final Vector2fc other, final float value) {
		super.set(other, value);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f set(final Vector2dc other, final float value) {
		super.set(other, value);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f set(final Vector2ic other, final float value) {
		super.set(other, value);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f set(final float value) {
		super.set(value);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f set(final float x, final float y, final float z) {
		super.set(x, y, z);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f set(final double value) {
		super.set(value);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f set(final double value, final double value2, final double value3) {
		super.set(value, value2, value3);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3f sub(final Vector3fc other) {
		super.sub(other);
		return this;
	}

	@Override
	public Vertex3f sub(final float x, final float y, final float z) {
		super.sub(x, y, z);
		return this;
	}

	@Override
	public Vertex3f add(final Vector3fc other) {
		super.add(other);
		return this;
	}

	@Override
	public Vertex3f add(final float x, final float y, final float z) {
		super.add(x, y, z);
		return this;
	}

	@Override
	public Vertex3f fma(final Vector3fc other, final Vector3fc second) {
		super.fma(other, second);
		return this;
	}

	@Override
	public Vertex3f fma(final float value, final Vector3fc other) {
		super.fma(value, other);
		return this;
	}

	@Override
	public Vertex3f mulAdd(final Vector3fc other, final Vector3fc second) {
		super.mulAdd(other, second);
		return this;
	}

	@Override
	public Vertex3f mulAdd(final float value, final Vector3fc other) {
		super.mulAdd(value, other);
		return this;
	}

	@Override
	public Vertex3f mul(final Vector3fc other) {
		super.mul(other);
		return this;
	}

	@Override
	public Vertex3f div(final Vector3fc other) {
		super.div(other);
		return this;
	}

	@Override
	public Vertex3f mul(final float value) {
		super.mul(value);
		return this;
	}

	@Override
	public Vertex3f mul(final float x, final float y, final float z) {
		super.mul(x, y, z);
		return this;
	}

	@Override
	public Vertex3f div(final float value) {
		super.div(value);
		return this;
	}

	@Override
	public Vertex3f div(final float x, final float y, final float z) {
		super.div(x, y, z);
		return this;
	}

	@Override
	public Vertex3f rotateAxis(final float value, final float value2, final float value3, final float value4) {
		super.rotateAxis(value, value2, value3, value4);
		return this;
	}

	@Override
	public Vertex3f rotateX(final float value) {
		super.rotateX(value);
		return this;
	}

	@Override
	public Vertex3f rotateY(final float value) {
		super.rotateY(value);
		return this;
	}

	@Override
	public Vertex3f rotateZ(final float value) {
		super.rotateZ(value);
		return this;
	}

	@Override
	public Vertex3f normalize() {
		super.normalize();
		return this;
	}

	@Override
	public Vertex3f normalize(final float value) {
		super.normalize(value);
		return this;
	}

	@Override
	public Vertex3f cross(final Vector3fc other) {
		super.cross(other);
		return this;
	}

	@Override
	public Vertex3f cross(final float x, final float y, final float z) {
		super.cross(x, y, z);
		return this;
	}

	@Override
	public Vertex3f min(final Vector3fc other) {
		super.min(other);
		return this;
	}

	@Override
	public Vertex3f max(final Vector3fc other) {
		super.max(other);
		return this;
	}

	@Override
	public Vertex3f zero() {
		super.zero();
		return this;
	}

	@Override
	public Vertex3f negate() {
		super.negate();
		return this;
	}

	@Override
	public Vertex3f absolute() {
		super.absolute();
		return this;
	}

	@Override
	public Vertex3f reflect(final Vector3fc other) {
		super.reflect(other);
		return this;
	}

	@Override
	public Vertex3f reflect(final float x, final float y, final float z) {
		super.reflect(x, y, z);
		return this;
	}

	@Override
	public Vertex3f half(final Vector3fc other) {
		super.half(other);
		return this;
	}

	@Override
	public Vertex3f half(final float x, final float y, final float z) {
		super.half(x, y, z);
		return this;
	}

	@Override
	public Vertex3f lerp(final Vector3fc other, final float value) {
		super.lerp(other, value);
		return this;
	}

	@Override
	public Vertex3f floor() {
		super.floor();
		return this;
	}

	@Override
	public Vertex3f ceil() {
		super.ceil();
		return this;
	}

	@Override
	public Vertex3f round() {
		super.round();
		return this;
	}

	@Override
	public PointEquation equation() {
		if (this.cachedEquation == null || !this.cachedEquation.matches(this.x(), this.y(), this.z())) {
			this.cachedEquation = Vertex3fc.super.equation();
		}
		return this.cachedEquation;
	}
}
