package expression.generic.expr;

import expression.generic.expr.computer.Computer;

public class GMultiply<T extends Number> extends GAbstractBinary<T> {
    public GMultiply(GExpression<T> left, GExpression<T> right, Computer<T> computer) {
        super(left, right, computer);
    }

    @Override
    protected T eval(T a, T b) {
        return computer.multiply(a, b);
    }

    @Override
    protected String getOperatorStr() {
        return "*";
    }
}
