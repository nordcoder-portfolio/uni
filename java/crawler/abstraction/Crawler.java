package info.kgeorgiy.ja.Korzhikov.crawler.abstraction;

import java.util.Queue;
import java.util.Set;
import java.util.concurrent.*;
import java.util.function.Consumer;

// T - handled value type
// C - the type stage-consumers get
// two staged, makes cycle: first generates tasks for second and vice versa until reaching the specified depth
public class Crawler<T, C> {
    private final ExecutorService firstStagePool;
    private final ExecutorService secondStagePool;

    private final Consumer<StageData<T, C>> firstStageConsumer;

    public Crawler(final int firstStageWorkers, final int secondStageWorkers, final Consumer<StageData<T, C>> firstStage) {
        firstStagePool = Executors.newFixedThreadPool(firstStageWorkers);
        secondStagePool = Executors.newFixedThreadPool(secondStageWorkers);

        firstStageConsumer = firstStage;
    }

    public void crawl(int depth, T initialValue, C internalData) {
        Queue<T> frontier = new ConcurrentLinkedQueue<>();
        frontier.add(initialValue);
        final Set<T> visited = ConcurrentHashMap.newKeySet();

        visited.add(initialValue);
        for (int currentDepth = 1; currentDepth <= depth && !frontier.isEmpty(); currentDepth++) {
            final Phaser phaser = new Phaser(1);
            // :NOTE: за счёт чего не будет дублей в этом слое? // за счет очереди visited
            // (ответственность за уникальность элементов лежит на использующем код этого класса)
            final Queue<T> nextFrontier = new ConcurrentLinkedQueue<>();

            final CrawlData<T> crawlData = new CrawlData<>(
                    currentDepth < depth,
                    phaser,
                    nextFrontier,
                    visited,
                    firstStagePool,
                    secondStagePool
            );

            for (T value : frontier) {
                final StageData<T, C> stageData = new StageData<>(value, crawlData, internalData);

                phaser.register();
                firstStagePool.submit(() -> firstStageConsumer.accept(stageData));
            }

            phaser.arriveAndAwaitAdvance();
            frontier = nextFrontier;
        }
    }

    public void close() {
        firstStagePool.close();
        secondStagePool.close();
    }
}
