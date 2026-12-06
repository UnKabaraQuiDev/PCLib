package lu.kbra.pclib.geo.d2;

import org.joml.Vector2d;
import org.joml.Vector2dc;
import org.joml.Vector2fc;
import org.joml.Vector2ic;
import org.joml.Vector3dc;
import org.joml.Vector3fc;
import org.joml.Vector3ic;

import lu.kbra.pclib.geo.equation.PointEquation;

public class Vertex2d extends Vector2d implements Vertex2dc {

	private transient PointEquation cachedEquation;

	private static final long serialVersionUID = 1L;

	public Vertex2d() {
	}

	public Vertex2d(final Vector2dc point) {
		super(point);
	}

	public Vertex2d(final double x, final double y) {
		super(x, y);
	}

	@Override
	public Vertex2d clone() {
		return new Vertex2d(this);
	}

	@Override
	public Vertex2d set(final double value) {
		super.set(value);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2d set(final double x, final double y) {
		super.set(x, y);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2d set(final Vector2dc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2d set(final Vector2fc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2d set(final Vector2ic other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2d set(final Vector3dc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2d set(final Vector3fc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2d set(final Vector3ic other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2d perpendicular() {
		super.perpendicular();
		return this;
	}

	@Override
	public Vertex2d sub(final Vector2dc other) {
		super.sub(other);
		return this;
	}

	@Override
	public Vertex2d sub(final double x, final double y) {
		super.sub(x, y);
		return this;
	}

	@Override
	public Vertex2d sub(final Vector2fc other) {
		super.sub(other);
		return this;
	}

	@Override
	public Vertex2d mul(final double value) {
		super.mul(value);
		return this;
	}

	@Override
	public Vertex2d mul(final double x, final double y) {
		super.mul(x, y);
		return this;
	}

	@Override
	public Vertex2d mul(final Vector2dc other) {
		super.mul(other);
		return this;
	}

	@Override
	public Vertex2d div(final double value) {
		super.div(value);
		return this;
	}

	@Override
	public Vertex2d div(final double x, final double y) {
		super.div(x, y);
		return this;
	}

	@Override
	public Vertex2d div(final Vector2dc other) {
		super.div(other);
		return this;
	}

	@Override
	public Vertex2d div(final Vector2fc other) {
		super.div(other);
		return this;
	}

	@Override
	public Vertex2d normalize() {
		super.normalize();
		return this;
	}

	@Override
	public Vertex2d normalize(final double value) {
		super.normalize(value);
		return this;
	}

	@Override
	public Vertex2d add(final Vector2dc other) {
		super.add(other);
		return this;
	}

	@Override
	public Vertex2d add(final double x, final double y) {
		super.add(x, y);
		return this;
	}

	@Override
	public Vertex2d add(final Vector2fc other) {
		super.add(other);
		return this;
	}

	@Override
	public Vertex2d zero() {
		super.zero();
		return this;
	}

	@Override
	public Vertex2d negate() {
		super.negate();
		return this;
	}

	@Override
	public Vertex2d lerp(final Vector2dc other, final double value) {
		super.lerp(other, value);
		return this;
	}

	@Override
	public Vertex2d fma(final Vector2dc other, final Vector2dc second) {
		super.fma(other, second);
		return this;
	}

	@Override
	public Vertex2d fma(final double value, final Vector2dc other) {
		super.fma(value, other);
		return this;
	}

	@Override
	public Vertex2d min(final Vector2dc other) {
		super.min(other);
		return this;
	}

	@Override
	public Vertex2d max(final Vector2dc other) {
		super.max(other);
		return this;
	}

	@Override
	public Vertex2d floor() {
		super.floor();
		return this;
	}

	@Override
	public Vertex2d ceil() {
		super.ceil();
		return this;
	}

	@Override
	public Vertex2d round() {
		super.round();
		return this;
	}

	@Override
	public Vertex2d absolute() {
		super.absolute();
		return this;
	}

	@Override
	public PointEquation equation() {
		if (this.cachedEquation == null || !this.cachedEquation.matches(this.x(), this.y(), 0)) {
			this.cachedEquation = Vertex2dc.super.equation();
		}
		return this.cachedEquation;
	}
}
