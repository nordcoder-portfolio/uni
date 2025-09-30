package info.kgeorgiy.ja.Korzhikov.walk;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import info.kgeorgiy.ja.Korzhikov.walk.pathProcessor.PathProcessor;

public class SimpleWalker {
    private final PathProcessor processor;

    public SimpleWalker(PathProcessor processor) {
        this.processor = processor;
    }

    public void walk(Path inputPath) {
        try (BufferedReader reader = Files.newBufferedReader(inputPath)) {

            String name;
            while ((name = reader.readLine()) != null) {
                Path path;
                try {
                    path = Path.of(name);
                } catch (InvalidPathException e) {
                    processor.handleErr(name);
                    continue;
                }
                try {
                    processor.processPath(path);
                } catch (IOException e) {
                    processor.handleErr(name);
                }

            }
        } catch (IOException e) {
            Util.printError(e);
        }
    }
}
