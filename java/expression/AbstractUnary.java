package expression;

import java.util.Objects;

public abstract class AbstractUnary implements FullExpression{
    private final FullExpression expr;

    public AbstractUnary(FullExpression expr) {
        this.expr = expr;
    }

    abstract int eval(int a);
    abstract String getOperatorStr();

    @Override
    public int evaluate(int x) {
        return eval(expr.evaluate(x));
    }

    @Override
    public int evaluate(int x, int y, int z) {
        return eval(expr.evaluate(x, y, z));
    }

    @Override
    public String toString() {
        return getOperatorStr() + "(" + expr.toString() + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AbstractUnary that = (AbstractUnary) o;
        return Objects.equals(expr, that.expr);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(expr);
    }
}
