package lu.kbra.pclib.geo.d2;

import org.joml.Vector2dc;
import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.joml.Vector2ic;
import org.joml.Vector3dc;
import org.joml.Vector3fc;
import org.joml.Vector3ic;

import lu.kbra.pclib.geo.equation.PointEquation;

public class Vertex2f extends Vector2f implements Vertex2fc {

	private transient PointEquation cachedEquation;

	private static final long serialVersionUID = 1L;

	public Vertex2f() {
	}

	public Vertex2f(final Vector2fc point) {
		super(point);
	}

	public Vertex2f(final float x, final float y) {
		super(x, y);
	}

	@Override
	public Vertex2f clone() {
		return new Vertex2f(this);
	}

	@Override
	public Vertex2f set(final float value) {
		super.set(value);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2f set(final float x, final float y) {
		super.set(x, y);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2f set(final double value) {
		super.set(value);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2f set(final double value, final double value2) {
		super.set(value, value2);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2f set(final Vector2fc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2f set(final Vector2ic other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2f set(final Vector2dc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2f set(final Vector3dc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2f set(final Vector3fc other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2f set(final Vector3ic other) {
		super.set(other);
		this.cachedEquation = null;
		return this;
	}

	@Override
	public Vertex2f perpendicular() {
		super.perpendicular();
		return this;
	}

	@Override
	public Vertex2f sub(final Vector2fc other) {
		super.sub(other);
		return this;
	}

	@Override
	public Vertex2f sub(final float x, final float y) {
		super.sub(x, y);
		return this;
	}

	@Override
	public Vertex2f normalize() {
		super.normalize();
		return this;
	}

	@Override
	public Vertex2f normalize(final float value) {
		super.normalize(value);
		return this;
	}

	@Override
	public Vertex2f add(final Vector2fc other) {
		super.add(other);
		return this;
	}

	@Override
	public Vertex2f add(final float x, final float y) {
		super.add(x, y);
		return this;
	}

	@Override
	public Vertex2f zero() {
		super.zero();
		return this;
	}

	@Override
	public Vertex2f negate() {
		super.negate();
		return this;
	}

	@Override
	public Vertex2f mul(final float value) {
		super.mul(value);
		return this;
	}

	@Override
	public Vertex2f mul(final float x, final float y) {
		super.mul(x, y);
		return this;
	}

	@Override
	public Vertex2f mul(final Vector2fc other) {
		super.mul(other);
		return this;
	}

	@Override
	public Vertex2f div(final Vector2fc other) {
		super.div(other);
		return this;
	}

	@Override
	public Vertex2f div(final float value) {
		super.div(value);
		return this;
	}

	@Override
	public Vertex2f div(final float x, final float y) {
		super.div(x, y);
		return this;
	}

	@Override
	public Vertex2f lerp(final Vector2fc other, final float value) {
		super.lerp(other, value);
		return this;
	}

	@Override
	public Vertex2f fma(final Vector2fc other, final Vector2fc second) {
		super.fma(other, second);
		return this;
	}

	@Override
	public Vertex2f fma(final float value, final Vector2fc other) {
		super.fma(value, other);
		return this;
	}

	@Override
	public Vertex2f min(final Vector2fc other) {
		super.min(other);
		return this;
	}

	@Override
	public Vertex2f max(final Vector2fc other) {
		super.max(other);
		return this;
	}

	@Override
	public Vertex2f floor() {
		super.floor();
		return this;
	}

	@Override
	public Vertex2f ceil() {
		super.ceil();
		return this;
	}

	@Override
	public Vertex2f round() {
		super.round();
		return this;
	}

	@Override
	public Vertex2f absolute() {
		super.absolute();
		return this;
	}

	@Override
	public PointEquation equation() {
		if (this.cachedEquation == null || !this.cachedEquation.matches(this.x(), this.y(), 0)) {
			this.cachedEquation = Vertex2fc.super.equation();
		}
		return this.cachedEquation;
	}
}
