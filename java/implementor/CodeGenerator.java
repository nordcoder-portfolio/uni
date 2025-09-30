package info.kgeorgiy.ja.Korzhikov.implementor;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.stream.Collectors;

import static info.kgeorgiy.ja.Korzhikov.implementor.CodeConstants.*;

/**
 * A utility class for generating Java source code for an implementation of a given interface.
 * The generated code includes:
 * <ul>
 *     <li>The package declaration.</li>
 *     <li>The class declaration, appending "Impl" to the original interface name.</li>
 *     <li>Default implementations for all non-static, non-final methods.</li>
 * </ul>
 */
public class CodeGenerator {
    /**
     * This class is not intended to be instantiated.
     */
    private CodeGenerator() {}
    /**
     * Generates the complete Java source code for the implementation of the given interface.
     *
     * @param token the interface class
     * @return a string containing the entire class implementing given interface
     */
    public static String generate(Class<?> token) {
        return buildPackage(token) +
                createDeclaration(token) +
                buildDefaultMethodImplementations(token) +
                CLOSE_BRACE + LINE_SEPARATOR;
    }

    /**
     * Generates the package declaration for the given interface.
     *
     * @param token the interface class
     * @return the package declaration string or an empty string if the interface's package is null
     */
    private static String buildPackage(Class<?> token) {
        if (token.getPackage() != null) {
            return PACKAGE + SPACE + token.getPackageName() + SEMICOLON + LINE_SEPARATOR;
        }
        return "";
    }


    /**
     * Generates the class declaration line for class implementing given interface.
     * <p>
     * The generated class name is the simple name of the interface appended with "Impl".
     * </p>
     *
     * @param token the interface class
     * @return the class declaration string
     */
    private static String createDeclaration(Class<?> token) {
        return PUBLIC + SPACE + CLASS + SPACE + token.getSimpleName() + "Impl" + SPACE +
                IMPLEMENTS + SPACE + token.getCanonicalName() + SPACE + OPEN_BRACE + LINE_SEPARATOR;
    }


    /**
     * Generates the default method implementations for all applicable methods in the interface.
     *
     * @param token the interface class
     * @return a string with default implementations for each method
     */
    private static String buildDefaultMethodImplementations(Class<?> token) {
        return Arrays.stream(token.getMethods())
                .filter(CodeGenerator::checkMethodModifiers)
                .map(CodeGenerator::methodToString)
                .collect(Collectors.joining());
    }

    /**
     * Checks if a method can be implemented.
     * <p>
     * A method is considered implementable if it is neither static nor final.
     * </p>
     *
     * @param method the method to check
     * @return {@code true} if the method should be implemented; {@code false} otherwise
     */
    private static boolean checkMethodModifiers(Method method) {
        return !(Modifier.isStatic(method.getModifiers()) || Modifier.isFinal(method.getModifiers()));
    }


    /**
     * Generates a default implementation for the given method.
     * <p>
     * The implementation includes the method signature, an opening brace,
     * a default return value (if needed), and a closing brace.
     * </p>
     *
     * @param method the method to generate code for
     * @return a string representing the method implementation
     */
    private static String methodToString(Method method) {
        return LINE_SEPARATOR + TAB + PUBLIC + SPACE +
                method.getReturnType().getCanonicalName() + SPACE +
                method.getName() + "(" + getMethodParameters(method) + ")" + SPACE +
                OPEN_BRACE + LINE_SEPARATOR + TAB + TAB +
                getDefaultReturnValue(method.getReturnType()) + SEMICOLON + LINE_SEPARATOR +
                TAB + CLOSE_BRACE + LINE_SEPARATOR;
    }

    /**
     * Constructs the parameter list for the given method.
     *
     * @param method the method whose parameters are to be formatted
     * @return a string of comma-separated parameter declarations
     */
    private static String getMethodParameters(Method method) {
        return Arrays.stream(method.getParameters())
                .map(p -> p.getType().getCanonicalName() + SPACE + p.getName())
                .collect(Collectors.joining(COMMA));
    }

    /**
     * Determines the default return value for a given return type.
     *
     * @param returnType the return type of the method
     * @return a string representing the default return statement
     */
    private static String getDefaultReturnValue(Class<?> returnType) {
        if (returnType.equals(void.class)) return RETURN;
        if (returnType.isPrimitive()) {
            if (returnType.equals(boolean.class)) return RETURN + SPACE + FALSE;
            return RETURN + SPACE + ZERO;
        }
        return RETURN + SPACE + NULL;
    }
}