package expression.exceptions;

import expression.FullExpression;
import expression.Multiply;

public class CheckedMultiply extends Multiply {
    public CheckedMultiply(FullExpression left, FullExpression right) {
        super(left, right);
    }

    @Override
    public int eval(int x, int y) {
        if (x > 0) {
            if (y > Integer.MAX_VALUE / x || y < Integer.MIN_VALUE / x) {
                throw new CustomArithmeticException("overflow");
            }
        } else if (x < -1) {
            if (y > Integer.MIN_VALUE / x || y < Integer.MAX_VALUE / x) {
                throw new CustomArithmeticException("overflow");
            }
        } else if (x == -1) {
            if (y == Integer.MIN_VALUE) {
                throw new CustomArithmeticException("overflow");
            }
        }
        return x * y;
    }
}
