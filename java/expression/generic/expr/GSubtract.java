package expression.generic.expr;

import expression.generic.expr.computer.Computer;

public class GSubtract<T extends Number> extends GAbstractBinary<T> {
    public GSubtract(GExpression<T> left, GExpression<T> right, Computer<T> computer) {
        super(left, right, computer);
    }

    @Override
    protected T eval(T a, T b) {
        return computer.subtract(a, b);
    }

    @Override
    protected String getOperatorStr() {
        return "-";
    }
}
