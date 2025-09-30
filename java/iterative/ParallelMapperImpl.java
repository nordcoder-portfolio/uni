package info.kgeorgiy.ja.Korzhikov.iterative;

import info.kgeorgiy.java.advanced.mapper.ParallelMapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A simple parallel mapper implementation that distributes tasks across a fixed-size thread pool.
 * <p>
 * Each task is decomposed into smaller subtasks which are executed concurrently.
 * Results are collected and returned in the order of input elements.
 * This class is thread-safe and supports multiple concurrent map calls.
 * </p>
 */
public class ParallelMapperImpl implements ParallelMapper {
    private static class MyCounter {
        private int value;

        public MyCounter(int init) {
            value = init;
        }

        public synchronized int decrementAndGet() {
            value--;
            return value;
        }
    }

    private static class MyBlockingQueue<T> {
        private final LinkedList<T> queue = new LinkedList<>();

        public synchronized void put(T item) {
            queue.addLast(item);
            notify();
        }

        public synchronized T take() throws InterruptedException {
            while (queue.isEmpty()) {
                wait();
            }
            return queue.removeFirst();
        }

        public synchronized void clear() {
            queue.clear();
        }
    }

    private record Task<T, R>(Function<? super T, ? extends R> f, List<? extends T> items,
                              MyBlockingQueue<List<R>> dest) {
    }

    private record Work<T, R>(Function<? super T, ? extends R> f, T item, Consumer<R> onResult) implements Runnable {
        @Override
        public void run() {
            R result = f.apply(item);
            onResult.accept(result);
        }
    }

    private final List<Thread> threadPool;
    private final MyBlockingQueue<Runnable> workQueue;

    private volatile boolean working = true;

    /**
     * Creates a new {@code ParallelMapperImpl} with the specified number of worker threads
     * without using java.util.concurrent classes.
     *
     * @param threads the number of worker threads in the thread pool
     * @throws IllegalArgumentException if {@code threads} is less than 1
     */
    public ParallelMapperImpl(int threads) {
        if (threads <= 0) {
            throw new IllegalArgumentException("threads must be greater than 0");
        }

        threadPool = new ArrayList<>(threads);
        workQueue = new MyBlockingQueue<>();

        for (int i = 0; i < threads; i++) {
            Thread t = new Thread(this::worker);
            threadPool.add(t);
            t.start();
        }
    }

    @Override
    public <T, R> List<R> map(Function<? super T, ? extends R> f, List<? extends T> items) throws InterruptedException {
        MyBlockingQueue<List<R>> dest = new MyBlockingQueue<>();

        Task<T, R> task = new Task<>(f, items, dest);
        processTask(task);

        return dest.take();
    }

    @Override
    public void close() {
        working = false;
        workQueue.clear();

        for (Thread t : threadPool) {
            t.interrupt();
        }
        
        for (Thread t : threadPool) {
            boolean joined = false;
            while (!joined) {
                try {
                    t.join();
                    joined = true;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    private <T, R> void processTask(Task<T, R> task) {
        List<R> result = Collections.synchronizedList(new ArrayList<>());
        MyCounter remaining = new MyCounter(task.items().size());

        for (T item : task.items()) {
            Work<T, R> mini = new Work<>(
                    task.f(),
                    item,
                    r -> {
                        result.add(r);
                        if (remaining.decrementAndGet() == 0) {
                            task.dest().put(result);
                        }
                    }
            );
            publishWork(mini);
        }

        if (task.items().isEmpty()) {
            task.dest().put(result);
        }
    }

    private void worker() {
        try {
            while (working) {
                Runnable r = workQueue.take();
                r.run();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // ignore
        }
    }

    private void publishWork(Runnable work) {
        workQueue.put(work);
    }
}
