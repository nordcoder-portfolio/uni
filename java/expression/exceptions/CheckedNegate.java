package expression.exceptions;

import expression.FullExpression;
import expression.Negate;

public class CheckedNegate extends Negate {
    public CheckedNegate(FullExpression expr) {
        super(expr);
    }

    @Override
    public int eval(int x) {
        if (x == Integer.MIN_VALUE) {
            throw new CustomArithmeticException("overflow");
        }
        return -x;
    }
}
