package expression.exceptions;

import expression.Divide;
import expression.FullExpression;

public class CheckedDivide extends Divide {
    public CheckedDivide(FullExpression left, FullExpression right) {
        super(left, right);
    }

    @Override
    public int eval(int x, int y) {
        if (y == 0) {
            throw new CustomArithmeticException("Division by zero");
        }
        if (x == Integer.MIN_VALUE && y == -1) {
            throw new CustomArithmeticException("overflow");
        }
        return x / y;
    }
}
