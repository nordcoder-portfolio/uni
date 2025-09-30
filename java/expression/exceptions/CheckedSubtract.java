package expression.exceptions;

import expression.FullExpression;
import expression.Subtract;

public class CheckedSubtract extends Subtract {
    public CheckedSubtract(FullExpression left, FullExpression right) {
        super(left, right);
    }

    @Override
    public int eval(int x, int y) {
        if (y < 0 && x > Integer.MAX_VALUE + y) {
            throw new CustomArithmeticException("overflow");
        }
        if (y > 0 && x < Integer.MIN_VALUE + y) {
            throw new CustomArithmeticException("overflow");
        }
        return x - y;
    }
}
