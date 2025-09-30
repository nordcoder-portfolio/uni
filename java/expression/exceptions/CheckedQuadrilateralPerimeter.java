package expression.exceptions;

import expression.Const;
import expression.FullExpression;
import expression.QuadrilateralPerimeter;

public class CheckedQuadrilateralPerimeter extends QuadrilateralPerimeter {
    public CheckedQuadrilateralPerimeter(FullExpression left, FullExpression right) {
        super(left, right);
    }

    @Override
    public int eval(int a, int b) {
        if (a < 0 || b < 0) {
            throw new CustomArithmeticException("negative side");
        }
        return new CheckedMultiply(new CheckedAdd(new Const(a), new Const(b)), new Const(2)).evaluate(0);
    }
}
