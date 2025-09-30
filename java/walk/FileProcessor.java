package info.kgeorgiy.ja.Korzhikov.walk;

import java.nio.file.Path;

public interface FileProcessor {
    String process(Path p);
    String onFail();
}
