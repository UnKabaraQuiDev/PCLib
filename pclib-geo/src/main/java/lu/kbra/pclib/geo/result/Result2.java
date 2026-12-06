package lu.kbra.pclib.geo.result;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import lu.kbra.pclib.datastructure.tuple.ReadOnlyPairImpl;

/** A read-only tuple with exactly one selected alternative. */
public final class Result2<A, B> extends ReadOnlyPairImpl<A, B> {

	private final int selectedIndex;

	private Result2(final A first, final B second, final int selectedIndex) {
		super(first, second);
		this.selectedIndex = selectedIndex;
	}

	public static <A, B> Result2<A, B> first(final A value) {
		return new Result2<>(Objects.requireNonNull(value), null, 0);
	}

	public Optional<A> firstOption() {
		return Optional.ofNullable(this.getKey());
	}

	public static <A, B> Result2<A, B> second(final B value) {
		return new Result2<>(null, Objects.requireNonNull(value), 1);
	}

	public Optional<B> secondOption() {
		return Optional.ofNullable(this.getValue());
	}

	public int selectedIndex() {
		return this.selectedIndex;
	}

	public Object selectedValue() {
		return this.get(this.selectedIndex);
	}

	public <T> T fold(final Function<? super A, ? extends T> first,
			final Function<? super B, ? extends T> second) {
		switch (this.selectedIndex) {
		case 0:
			return first.apply(this.getKey());
		case 1:
			return second.apply(this.getValue());
		default:
			throw new AssertionError(this.selectedIndex);
		}
	}
}
