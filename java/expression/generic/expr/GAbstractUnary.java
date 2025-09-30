package expression.generic.expr;

import expression.generic.expr.computer.Computer;

import java.util.Objects;

public abstract class GAbstractUnary<T extends Number> implements GExpression<T> {
    private final GExpression<T> expression;
    protected final Computer<T> computer;

    public GAbstractUnary(GExpression<T> left, Computer<T> computer) {
        this.expression = left;
        this.computer = computer;
    }

    protected abstract T eval(T a);
    protected abstract String getOperatorStr();

    @Override
    public T evaluate(T x) {
        return eval(expression.evaluate(x));
    }

    @Override
    public T evaluate(T x, T y, T z) {
        return eval(expression.evaluate(x, y, z));
    }

    @Override
    public String toString() {
        return getOperatorStr() + "(" + expression.toString() + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GAbstractUnary<?> that = (GAbstractUnary<?>) o;
        return Objects.equals(expression, that.expression) && Objects.equals(computer, that.computer);
    }

    @Override
    public int hashCode() {
        return Objects.hash(expression, computer);
    }
}
