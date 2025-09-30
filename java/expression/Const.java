package expression;

import java.util.Objects;

public class Const implements FullExpression {
    private final int arg;
    public Const(int arg) {
        this.arg = arg;
    }
    @Override
    public int evaluate(int x) {
        return arg;
    }

    @Override
    public int evaluate(int x, int y, int z) {
        return arg;
    }

    @Override
    public String toString() {
        return Integer.toString(arg);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Const aConst = (Const) o;
        return arg == aConst.arg;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(arg);
    }
}
