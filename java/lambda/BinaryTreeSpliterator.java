package info.kgeorgiy.ja.Korzhikov.lambda;

import info.kgeorgiy.java.advanced.lambda.Trees;

import java.util.*;

//note -- можно создать абстрактный класс, куда вынести много общих вещей из сплититераторов, потом уже от него их отнаследовать
public class BinaryTreeSpliterator<T> extends AbstractBinaryTreeSpliterator<T, Trees.Binary<T>> {
    public BinaryTreeSpliterator(Trees.Binary<T> root) {
        super(root);
    }

    private BinaryTreeSpliterator(Deque<Trees.Binary<T>> d) {
        super(d);
    }

    protected void pushLeft(Trees.Binary<T> current) {
        while (current instanceof Trees.Binary.Branch<T> branch) {
            deque.push(branch.right());
            current = branch.left();
        }
        deque.push(current);
    }

    @Override
    protected boolean isLeaf(Trees.Binary<T> node) {
        return node instanceof Trees.Leaf<T>;
    }

    @Override
    protected T getValue(Trees.Binary<T> node) {
        return ((Trees.Leaf<T>) node).value();
    }

    @Override
    protected Spliterator<T> dequeFactory(Deque<Trees.Binary<T>> nodes) {
        return new BinaryTreeSpliterator<>(nodes);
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
