package info.kgeorgiy.ja.Korzhikov.implementor;

import info.kgeorgiy.java.advanced.implementor.Impler;
import info.kgeorgiy.java.advanced.implementor.ImplerException;
import info.kgeorgiy.java.advanced.implementor.tools.JarImpler;

import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Objects;


/**
 * An implementation of the {@code Impler} and {@code JarImpler} interfaces.
 * <p>
 * This class is responsible for generating an implementation source code for a given interface,
 * compiling it, and packaging the compiled class into a jar file.
 * </p>
 */
public class Implementor implements Impler, JarImpler {
    /**
     * Public default constructor.
     */
    public Implementor() {}

    /**
     * Generates the implementation source code for the specified interface and writes it to a file.
     *
     * @param token the interface to be implemented
     * @param root  the directory where the generated source file will be placed
     * @throws ImplerException if the interface cannot be implemented or an I/O error occurs
     */
    @Override
    public void implement(Class<?> token, Path root) throws ImplerException {
        checkIfImplementable(token);
        checkIfImplementable(token);
        Path filePath = FileUtils.createPath(root, token, ".java");
        FileUtils.createDirsToFilePath(filePath);
        try (BufferedWriter writer = Files.newBufferedWriter(filePath)) {
            writer.write(CodeGenerator.generate(token));
        } catch (IOException e) {
            throw new ImplerException("Failed to write file", e);
        }
    }

    /**
     * Generates the implementation source code, compiles it, and packages the compiled class into a jar file.
     *
     * @param token   the interface to be implemented
     * @param jarFile the path to the jar file to be created
     * @throws ImplerException if any step in the process fails
     */
    @Override
    public void implementJar(Class<?> token, Path jarFile) throws ImplerException {
        checkIfImplementable(token);
        FileUtils.createDirsToFilePath(jarFile);
        Path tempDir = FileUtils.createTempDir(jarFile);
        try {
            implement(token, tempDir);
            Compiler.compile(token, tempDir);
            JarBuilder.createJar(jarFile, token, tempDir);
        } finally {
            FileUtils.deleteDirectory(tempDir.toFile());
        }
    }

    /**
     * Validates that the given token can be implemented.
     *
     * @param token the class or interface to check
     * @throws ImplerException if the token is private or not an interface
     */
    private void checkIfImplementable(Class<?> token) throws ImplerException {
        if (Modifier.isPrivate(token.getModifiers())) {
            throw new ImplerException("Can't implement private interface");
        }
        if (!token.isInterface()) {
            throw new ImplerException("Class must be an interface");
        }
    }

    /**
     * The main method which executes code based on provided arguments.
     * Usage:
     * <ul>
     *     <li>One argument: generates an implementation source file for the given interface.</li>
     *     <li>Three arguments with first argument "-jar": generates an implementation, compiles it, and packages it into a jar file.</li>
     * </ul>
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        if (args == null || args.length < 1 || Arrays.stream(args).anyMatch(Objects::isNull)) {
            System.err.println("Invalid arguments");
            return;
        }
        Implementor implementor = new Implementor();
        try {
            if (args.length == 1) {
                implementor.implement(Class.forName(args[0]), Path.of(""));
            } else if (args.length == 3 && "-jar".equals(args[0])) {
                implementor.implementJar(Class.forName(args[1]), Path.of(args[2]));
            } else {
                System.err.println("Invalid arguments");
            }
        } catch (ImplerException | ClassNotFoundException e) {
            System.err.println(e.getMessage());
        }
    }
}
