package info.kgeorgiy.ja.Korzhikov.crawler.abstraction;

import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Phaser;

public record CrawlData<T>(boolean shouldContinue,
                           Phaser phaser,
                           Queue<T> nextFrontier,
                           Set<T> visited,
                           ExecutorService first,
                           ExecutorService second) {
}
