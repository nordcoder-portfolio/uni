package info.kgeorgiy.ja.Korzhikov.crawler;

import java.io.IOException;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentMap;

public record WebData(Queue<String> downloaded, ConcurrentMap<String, IOException> errors, List<String> excluded) {
}
