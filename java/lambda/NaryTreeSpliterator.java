package info.kgeorgiy.ja.Korzhikov.lambda;

import info.kgeorgiy.java.advanced.lambda.Trees;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Spliterator;

public class NaryTreeSpliterator<T> extends AbstractTreeSpliterator<T, Trees.Nary<T>> {
    public NaryTreeSpliterator(Trees.Nary<T> root) {
        super(root);
    }

    private NaryTreeSpliterator(Deque<Trees.Nary<T>> deque) {
        super(deque);
    }


    protected void pushLeft(Trees.Nary<T> current) {
        while (current instanceof Trees.Nary.Node<T> node) {
            for (int i = node.children().size() - 1; i >= 1; i--) {
                deque.push(node.children().get(i));
            }
            current = node.children().get(0);
        }

        deque.push(current);
    }

    @Override
    protected boolean isLeaf(Trees.Nary<T> node) {
        return node instanceof Trees.Leaf<T>;
    }

    @Override
    protected T getValue(Trees.Nary<T> node) {
        return ((Trees.Leaf<T>) node).value();
    }

    @Override
    protected Deque<Trees.Nary<T>> splitDeque() {
        int size = deque.size() / 2;
        Deque<Trees.Nary<T>> newDeque = new ArrayDeque<>(size);
        Deque<Trees.Nary<T>> toRet = deque;
        for (int i = 0; i < size; i++) {
            newDeque.push(deque.pop());
        }
        deque = newDeque;
        return toRet;
    }

    @Override
    protected Spliterator<T> dequeFactory(Deque<Trees.Nary<T>> nodes) {
        return new NaryTreeSpliterator<>(nodes);
    }

    @Override
    public long estimateSize() {
        return Long.MAX_VALUE;
    }

    @Override
    public int characteristics() {
        return ORDERED | IMMUTABLE;
    }
}
