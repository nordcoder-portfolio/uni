package info.kgeorgiy.ja.Korzhikov.implementor;

import info.kgeorgiy.java.advanced.implementor.ImplerException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;

/**
 * A utility class for packaging a compiled class into a jar file.
 * <p>
 * This class creates a manifest, builds the jar entry name based on the package structure,
 * and copies the compiled class file into the jar.
 * </p>
 */
public class JarBuilder {
    /**
     * This class is not intended to be instantiated.
     */
    private JarBuilder() {}
    private static final String MANIFEST_VERSION = "1.0";
    private static final String CLASS_FILE_EXTENSION = ".class";

    /**
     * Creates a jar file containing the compiled implementation class.
     *
     * @param jarFile       the path to the jar file that will be created
     * @param token         the interface class for which the implementation was generated
     * @param tempDirectory the temporary directory containing the compiled class file
     * @throws ImplerException if an I/O error occurs during jar creation
     */
    public static void createJar(Path jarFile, Class<?> token, Path tempDirectory) throws ImplerException {
        Manifest manifest = buildManifest();
        try (JarOutputStream jarOut = new JarOutputStream(Files.newOutputStream(jarFile), manifest)) {
            String jarName = buildJarName(token);
            jarOut.putNextEntry(new ZipEntry(jarName));
            Path classFile = FileUtils.createPath(tempDirectory, token, CLASS_FILE_EXTENSION);
            Files.copy(classFile, jarOut);
        } catch (IOException e) {
            throw new ImplerException("Failed to build jar", e);
        }
    }

    /**
     * Builds a manifest with the default version.
     *
     * @return a Manifest object with the manifest version set
     */
    private static Manifest buildManifest() {
        Manifest manifest = new Manifest();
        Attributes attrs = manifest.getMainAttributes();
        attrs.put(Attributes.Name.MANIFEST_VERSION, MANIFEST_VERSION);
        return manifest;
    }

    /**
     * Builds the jar entry name using the package structure and the generated class name.
     *
     * @param token the interface class for which the implementation was generated
     * @return the jar name
     */
    private static String buildJarName(Class<?> token) {
        String packageName = token.getPackage() == null ? ""
                : token.getPackageName().replace('.', '/') + "/";
        return packageName + FileUtils.createClassName(token) + CLASS_FILE_EXTENSION;
    }
}