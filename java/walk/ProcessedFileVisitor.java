package info.kgeorgiy.ja.Korzhikov.walk;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.FileVisitResult;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;

public class ProcessedFileVisitor extends SimpleFileVisitor<Path> {
    private final Writer writer;
    private final FileProcessor fileProcessor;

    public ProcessedFileVisitor(Writer writer, FileProcessor fileProcessor) {
        this.writer = writer;
        this.fileProcessor = fileProcessor;
    }

    @Override
    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
        writer.write(fileProcessor.process(file) + " " + file.toString() + System.lineSeparator());

        return FileVisitResult.CONTINUE;
    }

    @Override
    public FileVisitResult visitFileFailed(Path file, IOException exc) throws IOException {
        writer.write(fileProcessor.onFail() + " " + file.toString() + System.lineSeparator());

        return FileVisitResult.CONTINUE;
    }

    public void logErr(String filename) throws IOException {
        writer.write(fileProcessor.onFail() + " " + filename + System.lineSeparator());
    }
}
