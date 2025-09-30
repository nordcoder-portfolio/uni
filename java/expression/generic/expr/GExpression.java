package expression.generic.expr;

public interface GExpression<T extends Number> {
    T evaluate(T x);
    T evaluate(T x, T y, T z);
}
