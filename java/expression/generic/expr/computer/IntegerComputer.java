package expression.generic.expr.computer;

import expression.Const;
import expression.exceptions.*;

public class IntegerComputer implements Computer<Integer> {
    @Override
    public Integer add(Integer a, Integer b) {
        return new CheckedAdd(new Const(a), new Const(b)).evaluate(0);
    }

    @Override
    public Integer subtract(Integer a, Integer b) {
        return new CheckedSubtract(new Const(a), new Const(b)).evaluate(0);
    }

    @Override
    public Integer multiply(Integer a, Integer b) {
        return new CheckedMultiply(new Const(a), new Const(b)).evaluate(0);
    }

    @Override
    public Integer divide(Integer a, Integer b) {
        return new CheckedDivide(new Const(a), new Const(b)).evaluate(0);
    }

    @Override
    public Integer negate(Integer a) {
        return new CheckedNegate(new Const(a)).evaluate(0);
    }

    @Override
    public Integer parseString(String s) {
        return Integer.parseInt(s);
    }

    @Override
    public Integer valueFromInt(int a) {
        return a;
    }
}
