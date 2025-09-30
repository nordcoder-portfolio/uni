package expression.generic.expr;

public class GConst<T extends Number> implements GExpression<T> {
    private final T value;

    public GConst(T value) {
        this.value = value;
    }

    @Override
    public T evaluate(T x) {
        return value;
    }

    @Override
    public T evaluate(T x, T y, T z) {
        return value;
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
