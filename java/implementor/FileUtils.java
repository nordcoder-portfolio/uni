package info.kgeorgiy.ja.Korzhikov.implementor;

import info.kgeorgiy.java.advanced.implementor.ImplerException;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A utility class for file operations used during implementation generation,
 * compilation, and packaging.
 */
public class FileUtils {
    /**
     * This class is not intended to be instantiated.
     */
    private FileUtils() {}
    private static final String TEMPORARY_DIR_NAME = "temp";
    private static final String CLASS_NAME_EXTENSION = "Impl";

    /**
     * Constructs a file path for a generated file based on the root directory, the package of the token,
     * and the specified file extension.
     *
     * @param root      the root directory
     * @param token     the interface for which the file is generated
     * @param extension the file extension
     * @return the complete path to the generated file
     */
    public static Path createPath(Path root, Class<?> token, String extension) {
        Path packagePath = root.resolve(token.getPackageName().replace('.', File.separatorChar));
        return packagePath.resolve(createClassName(token) + extension);
    }


    /**
     * Generates the class name for the implementation.
     *
     * @param token the interface to be implemented
     * @return the implementation class name
     */
    public static String createClassName(Class<?> token) {
        return token.getSimpleName() + CLASS_NAME_EXTENSION;
    }

    /**
     * Creates all directories necessary for the given file path.
     *
     * @param filePath the file path for which parent directories should be created
     * @throws ImplerException if an I/O error occurs during directory creation
     */
    public static void createDirsToFilePath(Path filePath) throws ImplerException {
        if (filePath.getParent() != null) {
            try {
                Files.createDirectories(filePath.getParent());
            } catch (IOException e) {
                throw new ImplerException("Failed to create directories", e);
            }
        }
    }

    /**
     * Creates a temporary directory in the parent directory of the specified path.
     *
     * @param filepath the path whose parent directory will contain the temp directory
     * @return the created temporary directory path
     * @throws ImplerException if an I/O error occurs during creation of the temporary directory
     */
    public static Path createTempDir(Path filepath) throws ImplerException {
        try {
            return Files.createTempDirectory(filepath.toAbsolutePath().getParent(), TEMPORARY_DIR_NAME);
        } catch (IOException e) {
            throw new ImplerException("Failed to create temp directory", e);
        }
    }

    /**
     * Recursively deletes a directory and all its contents.
     *
     * @param directory the directory to delete
     */
    public static void deleteDirectory(File directory) {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                deleteDirectory(file);
            }
        }
        if (!directory.delete()) {
            System.err.println(directory.getName() + " could not be deleted");
        }
    }
}
