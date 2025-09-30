package info.kgeorgiy.ja.Korzhikov.walk.pathProcessor;

import info.kgeorgiy.ja.Korzhikov.walk.ProcessedFileVisitor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;

public class LinearPathProcessor implements PathProcessor {
    private final ProcessedFileVisitor visitor;

    public LinearPathProcessor(ProcessedFileVisitor visitor) {
        this.visitor = visitor;
    }

    @Override
    public void processPath(Path path) throws IOException {
        visitor.visitFile(path, Files.readAttributes(path, BasicFileAttributes.class));
    }

    @Override
    public void handleErr(String filename) throws IOException {
        visitor.logErr(filename);
    }
}
