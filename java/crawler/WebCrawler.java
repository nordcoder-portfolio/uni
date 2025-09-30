package info.kgeorgiy.ja.Korzhikov.crawler;

import info.kgeorgiy.ja.Korzhikov.crawler.abstraction.Crawler;
import info.kgeorgiy.ja.Korzhikov.crawler.abstraction.StageData;
import info.kgeorgiy.java.advanced.crawler.*;

import java.io.IOException;
import java.net.MalformedURLException;
import java.util.*;
import java.util.concurrent.*;

public class WebCrawler implements NewCrawler {
    private final Downloader downloader;

    private final Crawler<String, WebData> crawler;

    public WebCrawler(final Downloader downloader,
                      final int downloaders,
                      final int extractors,
                      final int perHost) {

        this.downloader = Objects.requireNonNull(downloader);
        crawler = new Crawler<>(downloaders, extractors, this::downloadTask);
    }

    @Override
    public Result download(final String url, final int depth) {
        return download(url, depth, List.of());
    }

    @Override
    public Result download(final String startUrl,
                           final int depth,
                           final List<String> excludes) {
        if (isExcluded(startUrl, excludes)) {
            return new Result(List.of(), Map.of());
        }

        final Queue<String>            downloaded = new ConcurrentLinkedQueue<>();
        final ConcurrentMap<String, IOException> errors = new ConcurrentHashMap<>();

        final WebData data = new WebData(downloaded, errors, excludes);

        crawler.crawl(depth, startUrl, data);

        return new Result(List.copyOf(downloaded), Map.copyOf(errors));
    }

    @Override
    public void close() {
        crawler.close();
    }

    private void downloadTask(StageData<String, WebData> data) {
        try {
            Document doc = downloader.download(data.next());
            data.internalData().downloaded().add(data.next());

            if (data.crawlData().shouldContinue()) {
                data.crawlData().phaser().register();
                data.crawlData().second().submit(() -> extractTask(doc, data));
            }
        } catch (IOException e) {
            data.internalData().errors().put(data.next(), e);
        } finally {
            data.crawlData().phaser().arriveAndDeregister();
        }
    }

    private void extractTask(Document document, StageData<String, WebData> data) {
        try {
            for (String link : document.extractLinks()) {
                if (isExcluded(link, data.internalData().excluded()) || !data.crawlData().visited().add(link)) {
                    continue;
                }

                data.crawlData().nextFrontier().add(link);
            }
        } catch (IOException e) {
            // ignored
        } finally {
            data.crawlData().phaser().arriveAndDeregister();
        }
    }

    private static boolean isExcluded(final String link, final List<String> excludes) {
        String host;
        try {
            host = URLUtils.getHost(link);
        } catch (MalformedURLException e) {
            return true;
        }

        for (String ex : excludes) {
            if (host.contains(ex)) {
                return true;
            }
        }
        return false;
    }

    public static void main(String[] args) {
        if (args == null || args.length < 1 || args[0] == null) {
            System.err.println("Usage: WebCrawler url [depth [downloads [extractors [perHost]]]]");
            return;
        }

        final String url         = args[0];
        final int depth          = args.length > 1 ? Integer.parseInt(args[1]) : 1;
        final int downloaders    = args.length > 2 ? Integer.parseInt(args[2]) : 50;
        final int extractors     = args.length > 3 ? Integer.parseInt(args[3]) : 50;
        final int perHost        = args.length > 4 ? Integer.parseInt(args[4]) : 20;

        try (WebCrawler crawler =
                     new WebCrawler(new CachingDownloader(100), downloaders, extractors, perHost)) {

            Result res = crawler.download(url, depth);
            res.getDownloaded().forEach(System.out::println);
            if (!res.getErrors().isEmpty()) {
                System.out.println("\nErrors:");
                res.getErrors().forEach((u, e) -> System.out.println(u + " — " + e));
            }
        } catch (IOException e) {
            System.err.println("Cannot create CachingDownloader: " + e.getMessage());
        }
    }
}
