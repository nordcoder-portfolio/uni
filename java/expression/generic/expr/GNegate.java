package expression.generic.expr;

import expression.generic.expr.computer.Computer;

public class GNegate<T extends Number> extends GAbstractUnary<T> {
    public GNegate(GExpression<T> left, Computer<T> computer) {
        super(left, computer);
    }

    @Override
    protected T eval(T a) {
        return computer.negate(a);
    }

    @Override
    protected String getOperatorStr() {
        return "-";
    }
}
