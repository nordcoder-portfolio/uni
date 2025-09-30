package expression.exceptions;

import expression.Add;
import expression.FullExpression;

public class CheckedAdd extends Add {
    public CheckedAdd(FullExpression left, FullExpression right) {
        super(left, right);
    }

    @Override
    public int eval(int x, int y) {
        if (x > 0 && y > Integer.MAX_VALUE - x) {
            throw new CustomArithmeticException("overflow");
        }

        if (x < 0 && y < Integer.MIN_VALUE - x) {
            throw new CustomArithmeticException("overflow");
        }
        return x + y;
    }
}
