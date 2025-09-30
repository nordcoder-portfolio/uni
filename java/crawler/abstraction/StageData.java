package info.kgeorgiy.ja.Korzhikov.crawler.abstraction;

public record StageData<T, C>(T next, CrawlData<T> crawlData, C internalData) {
}
