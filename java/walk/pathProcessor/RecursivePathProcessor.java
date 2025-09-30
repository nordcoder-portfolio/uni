package info.kgeorgiy.ja.Korzhikov.walk.pathProcessor;

import info.kgeorgiy.ja.Korzhikov.walk.ProcessedFileVisitor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class RecursivePathProcessor implements PathProcessor {
    private final ProcessedFileVisitor visitor;

    public RecursivePathProcessor(ProcessedFileVisitor visitor) {
        this.visitor = visitor;
    }

    @Override
    public void processPath(Path path) throws IOException {
        Files.walkFileTree(path, visitor);
    }

    @Override
    public void handleErr(String filename) throws IOException {
        visitor.logErr(filename);
    }
}
