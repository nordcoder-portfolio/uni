package info.kgeorgiy.ja.Korzhikov.walk.pathProcessor;

import java.io.IOException;
import java.nio.file.Path;

public interface PathProcessor {
    void processPath(Path path) throws IOException;
    void handleErr(String filename) throws IOException;
}
