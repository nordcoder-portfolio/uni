package info.kgeorgiy.ja.Korzhikov.walk;

import info.kgeorgiy.ja.Korzhikov.walk.pathProcessor.PathProcessor;
import info.kgeorgiy.ja.Korzhikov.walk.pathProcessor.RecursivePathProcessor;

import java.io.Writer;

public class RecursiveWalk extends AbstractWalk {
    @Override
    PathProcessor getPathProcessor(Writer writer, FileProcessor fileProcessor) {
        return new RecursivePathProcessor(new ProcessedFileVisitor(writer, fileProcessor));
    }

    public static void main(String[] args) {
        new RecursiveWalk().run(args);
    }
}
