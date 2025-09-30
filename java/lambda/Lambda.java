package info.kgeorgiy.ja.Korzhikov.lambda;

import info.kgeorgiy.java.advanced.lambda.EasyLambda;
import info.kgeorgiy.java.advanced.lambda.Trees;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.stream.Collector;
// DELAY FIX ONLY PLEASE!!!!!!
// note -- ok ;)


public class Lambda implements EasyLambda {
    @Override
    public <T> Spliterator<T> binaryTreeSpliterator(Trees.Binary<T> tree) {
        return new BinaryTreeSpliterator<>(tree);
    }

    @Override
    public <T> Spliterator<T> sizedBinaryTreeSpliterator(Trees.SizedBinary<T> tree) {
        return new SizedBinaryTreeSpliterator<>(tree);
    }

    @Override
    public <T> Spliterator<T> naryTreeSpliterator(Trees.Nary<T> tree) {
        return new NaryTreeSpliterator<>(tree);
    }

    private static class Acc<T> {
        T value = null;
    }

    @Override
    public <T> Collector<T, ?, Optional<T>> first() {
        return createCollector((acc, elem) -> {
            if (acc.value == null) acc.value = elem;
        });
    }

    @Override
    public <T> Collector<T, ?, Optional<T>> last() {
        return createCollector((acc, elem) -> acc.value = elem);
    }

    private <T> Collector<T, ?, Optional<T>> createCollector(BiConsumer<Acc<T>, T> accumulator) {
        return Collector.of(
                Acc::new,
                accumulator,
                (acc1, acc2) -> {
                    throw new UnsupportedOperationException();
                },
                acc -> Optional.ofNullable(acc.value)
        );
    }

    @Override
    public <T> Collector<T, ?, Optional<T>> middle() {
        return Collector.of(
                () -> new Object() {
                    final Deque<T> slowDeque = new ArrayDeque<>();
                    int fastCount = 0;
                },
                (acc, item) -> {
                    acc.fastCount++;
                    acc.slowDeque.addLast(item);
                    if (acc.fastCount % 2 == 0) {
                        acc.slowDeque.removeFirst();
                    }
                },
                (acc1, acc2) -> {
                    throw new UnsupportedOperationException();
                },
                acc -> acc.slowDeque.isEmpty() ? Optional.empty() : Optional.of(acc.slowDeque.peekFirst())
        );
    }


    @Override
    public Collector<CharSequence, ?, String> commonPrefix() {
        return commonString(this::updateCommonPrefix);
    }


    @Override
    public Collector<CharSequence, ?, String> commonSuffix() {
        return commonString(this::updateCommonSuffix);
    }

    private static Collector<CharSequence, ?, String> commonString(BiConsumer<StringBuilder, CharSequence> f) {
        return Collector.of(
                () -> new Object() {
                    StringBuilder sb = new StringBuilder();
                    boolean changed = false;
                },

                (acc, str) -> {
                    if (!acc.changed) {
                        acc.sb.append(str);
                        acc.changed = true;
                    } else {
                        f.accept(acc.sb, str);
                    }
                },

                (left, right) -> {
                    throw new UnsupportedOperationException(); // todo common
                },

                acc -> acc.sb.toString()
        );
    }

    private void updateCommonPrefix(StringBuilder prefix, CharSequence str) {
        int minLength = Math.min(prefix.length(), str.length());
        int i = 0;
        while (i < minLength && prefix.charAt(i) == str.charAt(i)) {
            i++;
        }
        prefix.setLength(i);
    }

    private void updateCommonSuffix(StringBuilder suffix, CharSequence str) {
        int suffixLength = Math.min(suffix.length(), str.length());
        int i = 0;
        while (i < suffixLength && suffix.charAt(suffix.length() - 1 - i) == str.charAt(str.length() - 1 - i)) {
            i++;
        }
        suffix.delete(0, suffix.length() - i);
    }
}

