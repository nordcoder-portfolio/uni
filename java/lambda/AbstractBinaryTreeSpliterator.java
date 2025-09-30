package info.kgeorgiy.ja.Korzhikov.lambda;

import info.kgeorgiy.java.advanced.lambda.Trees;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Spliterator;

public abstract class AbstractBinaryTreeSpliterator<T, N> extends AbstractTreeSpliterator<T, N> {
    protected AbstractBinaryTreeSpliterator(N root) {
        super(root);
    }

    protected AbstractBinaryTreeSpliterator(Deque<N> d) {
        super(d);
    }

    @Override
    protected Deque<N> splitDeque() {
        N first = deque.pollFirst();
        Deque<N> initialDeque = deque;

        deque = new ArrayDeque<>();
        deque.push(first);
        return initialDeque;
    }
}
