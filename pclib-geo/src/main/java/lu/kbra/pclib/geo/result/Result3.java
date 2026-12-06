package lu.kbra.pclib.geo.result;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import lu.kbra.pclib.datastructure.tuple.ReadOnlyTripletImpl;

/** A read-only tuple with exactly one selected alternative. */
public final class Result3<A, B, C> extends ReadOnlyTripletImpl<A, B, C> {

	private final int selectedIndex;

	private Result3(final A first, final B second, final C third, final int selectedIndex) {
		super(first, second, third);
		this.selectedIndex = selectedIndex;
	}

	public static <A, B, C> Result3<A, B, C> first(final A value) {
		return new Result3<>(Objects.requireNonNull(value), null, null, 0);
	}

	public Optional<A> firstOption() {
		return Optional.ofNullable(this.getFirst());
	}

	public static <A, B, C> Result3<A, B, C> second(final B value) {
		return new Result3<>(null, Objects.requireNonNull(value), null, 1);
	}

	public Optional<B> secondOption() {
		return Optional.ofNullable(this.getSecond());
	}

	public static <A, B, C> Result3<A, B, C> third(final C value) {
		return new Result3<>(null, null, Objects.requireNonNull(value), 2);
	}

	public Optional<C> thirdOption() {
		return Optional.ofNullable(this.getThird());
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
			final Function<? super C, ? extends T> third) {
		switch (this.selectedIndex) {
		case 0:
			return first.apply(this.getFirst());
		case 1:
			return second.apply(this.getSecond());
		case 2:
			return third.apply(this.getThird());
		default:
			throw new AssertionError(this.selectedIndex);
		}
	}
}
