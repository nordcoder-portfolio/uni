package expression.generic.expr;

import expression.generic.expr.computer.Computer;

public class GAdd<T extends Number> extends GAbstractBinary<T> {
    public GAdd(GExpression<T> left, GExpression<T> right, Computer<T> computer) {
        super(left, right, computer);
    }

    @Override
    public T eval(T a, T b) {
        return computer.add(a, b);
    }

    @Override
    protected String getOperatorStr() {
        return "+";
    }
}
