package expression.generic.expr;

import expression.generic.expr.computer.Computer;

public class GDivide<T extends Number> extends GAbstractBinary<T> {
    public GDivide(GExpression<T> left, GExpression<T> right, Computer<T> computer) {
        super(left, right, computer);
    }

    @Override
    protected T eval(T a, T b) {
        return computer.divide(a, b);
    }

    @Override
    protected String getOperatorStr() {
        return "/";
    }
}
