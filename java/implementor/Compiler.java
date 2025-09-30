package info.kgeorgiy.ja.Korzhikov.implementor;

import info.kgeorgiy.java.advanced.implementor.ImplerException;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.File;
import java.net.URISyntaxException;
import java.nio.file.Path;

/**
 * A class for compiling generated Java source files.
 */
public class Compiler {
    /**
     * This class is not intended to be instantiated.
     */
    private Compiler() {}
    private static final String JAVA_FILE_EXTENSION = ".java";
    private static final String ENCODING = "UTF8";

    /**
     * Compiles the generated Java source file for the specified token (interface)
     * located in the given root directory.
     *
     * @param token the interface for which the implementation source was generated
     * @param root  the root directory where the generated source file is located
     * @throws ImplerException if the compiler is not found or compilation fails
     */
    public static void compile(Class<?> token, Path root) throws ImplerException {
        JavaCompiler compiler = obtainCompiler();
        Path sourceFile = obtainSourceFile(token, root);
        String classpath = obtainClassPath(token);
        String[] options = buildCompilerOptions(sourceFile, classpath);
        int exitCode = compiler.run(null, null, null, options);
        if (exitCode != 0) {
            throw new ImplerException("Compilation failed");
        }
    }

    /**
     * Creates the system Java compiler.
     *
     * @return the JavaCompiler instance
     * @throws ImplerException if the system compiler is not available
     */
    private static JavaCompiler obtainCompiler() throws ImplerException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new ImplerException("Could not find java compiler");
        }
        return compiler;
    }

    /**
     * Constructs the path to the generated Java source file.
     *
     * @param token the interface for which the source was generated
     * @param root  the root directory of the generated source file
     * @return the absolute path to the .java file
     */
    private static Path obtainSourceFile(Class<?> token, Path root) {
        return FileUtils.createPath(root, token, JAVA_FILE_EXTENSION).toAbsolutePath();
    }

    /**
     * Determines the classpath required for compilation.
     *
     * @param token the class whose location is used to build the classpath
     * @return the absolute path to the class file location
     * @throws ImplerException if the location URI cannot be obtained
     */
    private static String obtainClassPath(Class<?> token) throws ImplerException {
        try {
            return Path.of(token.getProtectionDomain().getCodeSource().getLocation().toURI()).toAbsolutePath().toString();
        } catch (URISyntaxException e) {
            throw new ImplerException("Could not get URI for " + token.getCanonicalName(), e);
        }
    }


    /**
     * Builds the options array to be passed to the Java compiler.
     *
     * @param sourceFile the path to the source file
     * @param classpath  the classpath string
     * @return an array of compiler options
     */
    private static String[] buildCompilerOptions(Path sourceFile, String classpath) {
        return new String[]{
                "-cp", classpath,
                "-encoding", ENCODING,
                sourceFile.toString()
        };
    }
}