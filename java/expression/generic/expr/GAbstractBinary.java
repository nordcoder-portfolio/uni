package expression.generic.expr;

import expression.generic.expr.computer.Computer;

import java.util.Objects;

public abstract class GAbstractBinary<T extends Number> implements GExpression<T> {
    private final GExpression<T> left;
    private final GExpression<T> right;
    protected final Computer<T> computer;

    public GAbstractBinary(GExpression<T> left, GExpression<T> right, Computer<T> computer) {
        this.left = left;
        this.right = right;
        this.computer = computer;
    }

    protected abstract T eval(T a, T b);
    protected abstract String getOperatorStr();


    @Override
    public T evaluate(T x) {
        return eval(left.evaluate(x), right.evaluate(x));
    }

    @Override
    public T evaluate(T x, T y, T z) {
        return eval(left.evaluate(x, y, z), right.evaluate(x, y, z));
    }

    @Override
    public String toString() {
        return "(" + left.toString() + " " + getOperatorStr() + " " +
                right.toString() + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GAbstractBinary<?> that = (GAbstractBinary<?>) o;
        return Objects.equals(left, that.left) && Objects.equals(right, that.right) && Objects.equals(computer, that.computer);
    }

    @Override
    public int hashCode() {
        return Objects.hash(left, right, computer, getOperatorStr());
    }
}
