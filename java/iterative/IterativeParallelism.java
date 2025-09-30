package info.kgeorgiy.ja.Korzhikov.iterative;

import info.kgeorgiy.java.advanced.iterative.ScalarIP;
import info.kgeorgiy.java.advanced.mapper.ParallelMapper;

import java.util.*;
import java.util.function.*;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Provides parallel implementations of scalar operations on lists using multiple threads.
 * <p>
 * This class splits the input list into chunks and processes each chunk in a separate thread.
 * The results from each thread are then combined using a specified combiner function or collector.
 * <p>
 * Implements {@link info.kgeorgiy.java.advanced.iterative.ScalarIP}
 * <p>
 * Thread-safety is ensured by isolating the computation for each chunk and
 * synchronizing the joining of threads after their execution.
 *
 * @author Korzhikov
 */

public class IterativeParallelism implements ScalarIP {
    private ParallelMapper mapper;

    private record Chunk<T>(List<T> data, int offset) {
    }

    private record Indexed<T>(int index, T value) {
    }

    /**
     * Default constructor
     */
    public IterativeParallelism() {

    }

    /**
     * Constructs a new {@code IterativeParallelism} instance using the given {@link ParallelMapper}
     * to execute operations in parallel.
     *
     * @param mapper the {@link ParallelMapper} to use for parallel processing of tasks.
     */
    public IterativeParallelism(ParallelMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public <T> int argMax(int threads, List<T> values, Comparator<? super T> comparator) throws InterruptedException {
        return processIndexed(threads, values,
                chunk -> findLocalIndexed(chunk, (a, b) -> comparator.compare(a, b) < 0),
                (i1, i2) -> chooseMaxIndexed(i1, i2, comparator));
    }

    @Override
    public <T> int argMin(int threads, List<T> values, Comparator<? super T> comparator) throws InterruptedException {
        return processIndexed(threads, values,
                chunk -> findLocalIndexed(chunk, (a, b) -> comparator.compare(a, b) > 0),
                (i1, i2) -> chooseMaxIndexed(i1, i2, comparator.reversed()));
    }

    @Override
    public <T> int indexOf(int threads, List<T> values, Predicate<? super T> predicate) throws InterruptedException {
        return processIndex(threads, values, chunk -> findFirstLocalIndex(chunk, predicate), Integer::min);
    }

    @Override
    public <T> int lastIndexOf(int threads, List<T> values, Predicate<? super T> predicate) throws InterruptedException {
        return processIndex(threads, values, chunk -> findLastLocalIndex(chunk, predicate), Integer::max);
    }

    @Override
    public <T> long sumIndices(int threads, List<? extends T> values, Predicate<? super T> predicate) throws InterruptedException {
        return iterativeParallelismHelper(threads, values, chunk -> computeLocalSum(chunk, predicate), Collectors.summingLong(Long::longValue));
    }

    private <T> int processIndexed(int threads, List<T> values,
                                   Function<Chunk<T>, Indexed<T>> processor,
                                   BinaryOperator<Indexed<T>> combiner) throws InterruptedException {
        Indexed<T> result = iterativeParallelismHelper(threads, values, processor,
                Collectors.collectingAndThen(
                        Collectors.reducing(combiner),
                        Optional::get
                ));
        return result.index();
    }

    private <T> Indexed<T> chooseMaxIndexed(Indexed<T> first, Indexed<T> second, Comparator<? super T> comparator) {
        int cmp = comparator.compare(first.value(), second.value());
        if (cmp == 0) {
            return first.index() <= second.index() ? first : second;
        }
        return cmp > 0 ? first : second;
    }

    private <T> int processIndex(int threads, List<T> values,
                                 Function<Chunk<T>, Integer> processor,
                                 BinaryOperator<Integer> combiner) throws InterruptedException {
        return iterativeParallelismHelper(threads, values, processor,
                Collectors.reducing(-1, (a, b) -> (a == -1) ? b : (b == -1 ? a : combiner.apply(a, b))));
    }

    private <T> Indexed<T> findLocalIndexed(Chunk<T> chunk, BiPredicate<T, T> condition) {
        return IntStream.range(0, chunk.data().size())
                .mapToObj(i -> new Indexed<>(chunk.offset() + i, chunk.data().get(i)))
                .reduce((a, b) -> condition.test(a.value(), b.value()) ? b : a)
                .orElseThrow(() -> new NoSuchElementException("Chunk is empty"));
    }

    private IntStream indexStream(int size, boolean forward) {
        return forward ? IntStream.range(0, size) : IntStream.iterate(size - 1, i -> i >= 0, i -> i - 1);
    }

    private <T> int findLocalIndex(Chunk<T> chunk, Predicate<? super T> pred, boolean first) {
        return indexStream(chunk.data().size(), first)
                .filter(i -> pred.test(chunk.data().get(i)))
                .map(i -> chunk.offset() + i)
                .findFirst()
                .orElse(-1);
    }

    private <T> int findFirstLocalIndex(Chunk<T> chunk, Predicate<? super T> pred) {
        return findLocalIndex(chunk, pred, true);
    }

    private <T> int findLastLocalIndex(Chunk<T> chunk, Predicate<? super T> pred) {
        return findLocalIndex(chunk, pred, false);
    }

    private <T> long computeLocalSum(Chunk<T> chunk, Predicate<? super T> pred) {
        return IntStream.range(0, chunk.data().size())
                .filter(i -> pred.test(chunk.data().get(i)))
                .mapToLong(i -> chunk.offset() + i)
                .sum();
    }

    private <T, R, C> C iterativeParallelismHelper(int threads, List<T> values,
                                                   Function<Chunk<T>, R> processor,
                                                   Collector<R, ?, C> collector) throws InterruptedException {
        if (threads < 1) {
            throw new IllegalArgumentException("It is not possible to compute without threads");
        }
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException("It is not possible to compute without values");
        }
        List<Chunk<T>> chunks = split(threads, values);
        List<R> results;
        if (mapper != null) {
            results = mapper.map(processor, chunks);
        } else {
            results = runThreads(chunks, processor);
        }

        return results.stream().collect(collector);
    }


    private <T, R> List<R> runThreads(List<Chunk<T>> chunks, Function<Chunk<T>, R> processor) throws InterruptedException {
        List<R> results = new ArrayList<>(Collections.nCopies(chunks.size(), null));
        List<Thread> threads = new ArrayList<>(chunks.size());

        for (int i = 0; i < chunks.size(); i++) {
            int finalI = i;
            threads.add(new Thread(() -> results.set(finalI, processor.apply(chunks.get(finalI)))));
            threads.get(i).start();
        }

        wait(threads);
        return results;
    }

    private void wait(List<Thread> threads) throws InterruptedException {
        boolean badThingHappened = false;
        for (Thread thread : threads) {
            while (true) {
                try {
                    thread.join();
                    break;
                } catch (InterruptedException e) {
                    badThingHappened = true;
                }
            }
        }

        if (badThingHappened) {
            Thread.currentThread().interrupt();
            throw new InterruptedException();
        }
    }

    private <T> List<Chunk<T>> split(int threads, List<T> values) {
        int size = values.size();
        int actualThreads = Math.min(threads, size);

        int base = size / actualThreads;
        int remainder = size % actualThreads;

        List<Chunk<T>> chunks = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < actualThreads; i++) {
            int end = start + base + (i < remainder ? 1 : 0);
            chunks.add(new Chunk<>(values.subList(start, end), start));
            start = end;
        }

        return chunks;
    }
}
