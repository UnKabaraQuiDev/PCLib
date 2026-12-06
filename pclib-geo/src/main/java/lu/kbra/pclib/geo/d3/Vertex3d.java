package lu.kbra.pclib.geo.d3;

import org.joml.Vector2dc;
import org.joml.Vector2fc;
import org.joml.Vector2ic;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3fc;
import org.joml.Vector3ic;
import org.joml.Vector4dc;
import org.joml.Vector4fc;
import org.joml.Vector4ic;

import lu.kbra.pclib.geo.equation.PointEquation;

public class Vertex3d extends Vector3d implements Vertex3dc {

	private transient PointEquation cachedEquation;

	private static final long serialVersionUID = 1L;

	public Vertex3d() {
	}

	public Vertex3d(final Vector3dc point) {
		super(point);
	}

	public Vertex3d(final double x, final double y, final double z) {
		super(x, y, z);
	}

	@Override
	public Vertex3d clone() {
		return new Vertex3d(this);
	}

	@Override
	public Vertex3d set(final Vector4dc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3d set(final Vector4fc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3d set(final Vector4ic other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3d set(final Vector3dc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3d set(final Vector3ic other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3d set(final Vector2dc other, final double value) {
		super.set(other, value);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3d set(final Vector2ic other, final double value) {
		super.set(other, value);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3d set(final Vector3fc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3d set(final Vector2fc other, final double value) {
		super.set(other, value);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3d set(final double value) {
		super.set(value);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3d set(final double x, final double y, final double z) {
		super.set(x, y, z);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex3d sub(final Vector3dc other) {
		super.sub(other);
		return this;
	}

	@Override
	public Vertex3d sub(final Vector3fc other) {
		super.sub(other);
		return this;
	}

	@Override
	public Vertex3d sub(final double x, final double y, final double z) {
		super.sub(x, y, z);
		return this;
	}

	@Override
	public Vertex3d add(final Vector3dc other) {
		super.add(other);
		return this;
	}

	@Override
	public Vertex3d add(final Vector3fc other) {
		super.add(other);
		return this;
	}

	@Override
	public Vertex3d add(final double x, final double y, final double z) {
		super.add(x, y, z);
		return this;
	}

	@Override
	public Vertex3d fma(final Vector3dc other, final Vector3dc second) {
		super.fma(other, second);
		return this;
	}

	@Override
	public Vertex3d fma(final double value, final Vector3dc other) {
		super.fma(value, other);
		return this;
	}

	@Override
	public Vertex3d fma(final Vector3fc other, final Vector3fc second) {
		super.fma(other, second);
		return this;
	}

	@Override
	public Vertex3d fma(final double value, final Vector3fc other) {
		super.fma(value, other);
		return this;
	}

	@Override
	public Vertex3d mulAdd(final Vector3dc other, final Vector3dc second) {
		super.mulAdd(other, second);
		return this;
	}

	@Override
	public Vertex3d mulAdd(final double value, final Vector3dc other) {
		super.mulAdd(value, other);
		return this;
	}

	@Override
	public Vertex3d mul(final Vector3dc other) {
		super.mul(other);
		return this;
	}

	@Override
	public Vertex3d mul(final Vector3fc other) {
		super.mul(other);
		return this;
	}

	@Override
	public Vertex3d div(final Vector3dc other) {
		super.div(other);
		return this;
	}

	@Override
	public Vertex3d div(final Vector3fc other) {
		super.div(other);
		return this;
	}

	@Override
	public Vertex3d mul(final double value) {
		super.mul(value);
		return this;
	}

	@Override
	public Vertex3d mul(final double x, final double y, final double z) {
		super.mul(x, y, z);
		return this;
	}

	@Override
	public Vertex3d rotateAxis(final double value, final double value2, final double value3, final double value4) {
		super.rotateAxis(value, value2, value3, value4);
		return this;
	}

	@Override
	public Vertex3d rotateX(final double value) {
		super.rotateX(value);
		return this;
	}

	@Override
	public Vertex3d rotateY(final double value) {
		super.rotateY(value);
		return this;
	}

	@Override
	public Vertex3d rotateZ(final double value) {
		super.rotateZ(value);
		return this;
	}

	@Override
	public Vertex3d div(final double value) {
		super.div(value);
		return this;
	}

	@Override
	public Vertex3d div(final double x, final double y, final double z) {
		super.div(x, y, z);
		return this;
	}

	@Override
	public Vertex3d normalize() {
		super.normalize();
		return this;
	}

	@Override
	public Vertex3d normalize(final double value) {
		super.normalize(value);
		return this;
	}

	@Override
	public Vertex3d cross(final Vector3dc other) {
		super.cross(other);
		return this;
	}

	@Override
	public Vertex3d cross(final double x, final double y, final double z) {
		super.cross(x, y, z);
		return this;
	}

	@Override
	public Vertex3d min(final Vector3dc other) {
		super.min(other);
		return this;
	}

	@Override
	public Vertex3d max(final Vector3dc other) {
		super.max(other);
		return this;
	}

	@Override
	public Vertex3d zero() {
		super.zero();
		return this;
	}

	@Override
	public Vertex3d negate() {
		super.negate();
		return this;
	}

	@Override
	public Vertex3d absolute() {
		super.absolute();
		return this;
	}

	@Override
	public Vertex3d reflect(final Vector3dc other) {
		super.reflect(other);
		return this;
	}

	@Override
	public Vertex3d reflect(final double x, final double y, final double z) {
		super.reflect(x, y, z);
		return this;
	}

	@Override
	public Vertex3d half(final Vector3dc other) {
		super.half(other);
		return this;
	}

	@Override
	public Vertex3d half(final double x, final double y, final double z) {
		super.half(x, y, z);
		return this;
	}

	@Override
	public Vertex3d lerp(final Vector3dc other, final double value) {
		super.lerp(other, value);
		return this;
	}

	@Override
	public Vertex3d floor() {
		super.floor();
		return this;
	}

	@Override
	public Vertex3d ceil() {
		super.ceil();
		return this;
	}

	@Override
	public Vertex3d round() {
		super.round();
		return this;
	}

	@Override
	public PointEquation equation() {
		if (this.cachedEquation == null || !this.cachedEquation.matches(this.x(), this.y(), this.z())) {
			this.cachedEquation = Vertex3dc.super.equation();
		}
		return this.cachedEquation;
	}
}
