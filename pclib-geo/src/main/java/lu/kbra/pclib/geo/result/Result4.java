package lu.kbra.pclib.geo.result;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import lu.kbra.pclib.datastructure.tuple.ReadOnlyQuadrupleImpl;

/** A read-only tuple with exactly one selected alternative. */
public final class Result4<A, B, C, D> extends ReadOnlyQuadrupleImpl<A, B, C, D> {

	private final int selectedIndex;

	private Result4(final A first, final B second, final C third, final D fourth, final int selectedIndex) {
		super(first, second, third, fourth);
		this.selectedIndex = selectedIndex;
	}

	public static <A, B, C, D> Result4<A, B, C, D> first(final A value) {
		return new Result4<>(Objects.requireNonNull(value), null, null, null, 0);
	}

	public Optional<A> firstOption() {
		return Optional.ofNullable(this.getFirst());
	}

	public static <A, B, C, D> Result4<A, B, C, D> second(final B value) {
		return new Result4<>(null, Objects.requireNonNull(value), null, null, 1);
	}

	public Optional<B> secondOption() {
		return Optional.ofNullable(this.getSecond());
	}

	public static <A, B, C, D> Result4<A, B, C, D> third(final C value) {
		return new Result4<>(null, null, Objects.requireNonNull(value), null, 2);
	}

	public Optional<C> thirdOption() {
		return Optional.ofNullable(this.getThird());
	}

	public static <A, B, C, D> Result4<A, B, C, D> fourth(final D value) {
		return new Result4<>(null, null, null, Objects.requireNonNull(value), 3);
	}

	public Optional<D> fourthOption() {
		return Optional.ofNullable(this.getFourth());
	}

	public int selectedIndex() {
		return this.selectedIndex;
	}

	public Object selectedValue() {
		return this.get(this.selectedIndex);
	}

	public <T> T fold(
			final Function<? super A, ? extends T> first,
			final Function<? super B, ? extends T> second,
			final Function<? super C, ? extends T> third,
			final Function<? super D, ? extends T> fourth) {
		switch (this.selectedIndex) {
		case 0:
			return first.apply(this.getFirst());
		case 1:
			return second.apply(this.getSecond());
		case 2:
			return third.apply(this.getThird());
		case 3:
			return fourth.apply(this.getFourth());
		default:
			throw new AssertionError(this.selectedIndex);
		}
	}
}
