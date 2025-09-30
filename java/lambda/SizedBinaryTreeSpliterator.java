package info.kgeorgiy.ja.Korzhikov.lambda;

import info.kgeorgiy.java.advanced.lambda.Trees;

import java.util.Deque;
import java.util.Spliterator;

public class SizedBinaryTreeSpliterator<T> extends AbstractBinaryTreeSpliterator<T, Trees.SizedBinary<T>> {
    public SizedBinaryTreeSpliterator(Trees.SizedBinary<T> root) {
        super(root);
    }

    private SizedBinaryTreeSpliterator(Deque<Trees.SizedBinary<T>> d) {
        super(d);
    }

    protected void pushLeft(Trees.SizedBinary<T> current) {
        while (current instanceof Trees.SizedBinary.Branch<T> branch) {
            deque.push(branch.right());
            current = branch.left();
        }

        deque.push(current);
    }

    @Override
    protected boolean isLeaf(Trees.SizedBinary<T> node) {
        return node instanceof Trees.Leaf<T>;
    }

    @Override
    protected T getValue(Trees.SizedBinary<T> node) {
        return ((Trees.Leaf<T>) node).value();
    }

    @Override
    protected Spliterator<T> dequeFactory(Deque<Trees.SizedBinary<T>> nodes) {
        return new SizedBinaryTreeSpliterator<>(nodes);
    }

    @Override
    public long estimateSize() {
        long counter = 0;
        for (Trees.SizedBinary<T> node : deque) {
            counter += node.size();
        }

        return counter;
    }

    @Override
    public int characteristics() {
        return ORDERED | SIZED | IMMUTABLE | SUBSIZED;
    }
}
