package info.kgeorgiy.ja.Korzhikov.lambda;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Spliterator;
import java.util.function.Consumer;

public abstract class AbstractTreeSpliterator<T, N> implements Spliterator<T> {
    protected Deque<N> deque;

    protected AbstractTreeSpliterator(N root) {
        deque = new ArrayDeque<>();
        deque.push(root);
    }

    protected AbstractTreeSpliterator(Deque<N> d) {
        deque = d;
    }

    @Override
    public boolean tryAdvance(Consumer<? super T> action) {
        if (deque.isEmpty()) return false;

        N node = deque.pop();
        if (isLeaf(node)) {
            action.accept(getValue(node));
            return true;
        } else {
            pushLeft(node);
        }

        return tryAdvance(action);
    }

    @Override
    public Spliterator<T> trySplit() {
        if (deque.isEmpty() || deque.size() == 1 && isLeaf(deque.peekFirst())) {
            return null;
        }

        return dequeFactory(splitDeque());
    }

    @Override
    public abstract long estimateSize();

    @Override
    public abstract int characteristics();

    protected abstract void pushLeft(N current);
    protected abstract boolean isLeaf(N node);
    protected abstract T getValue(N node);
    protected abstract Deque<N> splitDeque();
    protected abstract Spliterator<T> dequeFactory(Deque<N> nodes);
}
