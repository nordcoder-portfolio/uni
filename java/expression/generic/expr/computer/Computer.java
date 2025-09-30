package expression.generic.expr.computer;

public interface Computer<T extends Number> {
    T add(T a, T b);
    T subtract(T a, T b);
    T multiply(T a, T b);
    T divide(T a, T b);
    T negate(T a);
    T parseString(String s);
    T valueFromInt(int a);
}
