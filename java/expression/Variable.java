package expression;

import java.util.Objects;

public class Variable implements FullExpression {
    private final String name;
    public Variable(String name) {
        this.name = name;
    }
    @Override
    public int evaluate(int x) {
        return x;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Variable variable = (Variable) o;
        return Objects.equals(name, variable.name);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(name);
    }

    @Override
    public int evaluate(int x, int y, int z) {
        return switch (Character.toString(name.charAt(name.length() - 1))) {
            case "x" -> x;
            case "y" -> y;
            case "z" -> z;
            default -> 0;
        };
    }

    @Override
    public String toString() {
        return name;
    }

}
