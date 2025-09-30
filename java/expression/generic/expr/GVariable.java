package expression.generic.expr;

import java.util.Objects;

public class GVariable<T extends Number> implements GExpression<T> {
    private final String name;

    public GVariable(String name) {
        this.name = name;
    }

    @Override
    public T evaluate(T x) {
        return x;
    }

    @Override
    public T evaluate(T x, T y, T z) {
        return switch (name) {
            case "x" -> x;
            case "y" -> y;
            case "z" -> z;
            default -> null;
        };
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GVariable<?> gVariable = (GVariable<?>) o;
        return Objects.equals(name, gVariable.name);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(name);
    }
}
