package expression.exceptions;

import expression.Const;
import expression.FullExpression;
import expression.RightTriangleArea;

public class CheckedRightTriangleArea extends RightTriangleArea {
    public CheckedRightTriangleArea(FullExpression left, FullExpression right) {
        super(left, right);
    }

    @Override
    public int eval(int a, int b) {
        if (a < 0 || b < 0) {
            throw new CustomArithmeticException("negative side");
        }
        if (willMultiplyOverflow(a,b)) {
            return new CheckedMultiply(new CheckedDivide(new Const(a), new Const(2)), new Const(b)).evaluate(0);
        } else {
            return new CheckedDivide(new CheckedMultiply(new Const(a), new Const(b)), new Const(2)).evaluate(0);
        }

    }

    private boolean willMultiplyOverflow(int x, int y) {
        if (x > 0) {
            return y > Integer.MAX_VALUE / x || y < Integer.MIN_VALUE / x;
        } else if (x < -1) {
            return y > Integer.MIN_VALUE / x || y < Integer.MAX_VALUE / x;
        } else if (x == -1) {
            return y == Integer.MIN_VALUE;
        }
        return false;
    }
}
