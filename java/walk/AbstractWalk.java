package info.kgeorgiy.ja.Korzhikov.walk;

import info.kgeorgiy.ja.Korzhikov.walk.hash.HashFileProcessor;
import info.kgeorgiy.ja.Korzhikov.walk.pathProcessor.PathProcessor;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;

public abstract class AbstractWalk {
    private final String HASH_ALGORITHM_NAME = "SHA-256";

    abstract PathProcessor getPathProcessor(Writer writer, FileProcessor fileProcessor);

    protected void run(String[] args) {
        if (args == null) {
            System.err.println("args is null");
            return;
        }

        if (args.length != 2) {
            System.err.println("number of arguments must be equal to 2");
            return;
        }

        if (args[0] == null || args[1] == null) {
            System.err.println("first argument or second argument is null");
            return;
        }

        Path inputPath;
        Path outputPath;

        try {
            inputPath = Path.of(args[0]);
            outputPath = Path.of(args[1]);
        } catch (InvalidPathException e) {
            Util.printError(e);
            return;
        }

        if (outputPath.getParent() != null) {
            try {
                Files.createDirectories(outputPath.getParent());
            } catch (IOException e) {
                Util.printError(e);
                return;
            }
        }

        FileProcessor processor;
        try {
            processor = new HashFileProcessor(HASH_ALGORITHM_NAME);
        } catch (NoSuchAlgorithmException e) {
            Util.printError(e);
            return;
        }

        try (BufferedWriter writer = Files.newBufferedWriter(outputPath)) {
            new SimpleWalker(getPathProcessor(writer, processor)).walk(inputPath);
        } catch (IOException e) {
            Util.printError(e);
        }
    }
}
