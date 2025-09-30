package info.kgeorgiy.ja.Korzhikov.walk;

import info.kgeorgiy.ja.Korzhikov.walk.pathProcessor.LinearPathProcessor;
import info.kgeorgiy.ja.Korzhikov.walk.pathProcessor.PathProcessor;

import java.io.Writer;

public class Walk extends AbstractWalk {
    @Override
    PathProcessor getPathProcessor(Writer writer, FileProcessor processor) {
        return new LinearPathProcessor(new ProcessedFileVisitor(writer, processor));
    }

    public static void main(String[] args) {
        new Walk().run(args);
    }
}
