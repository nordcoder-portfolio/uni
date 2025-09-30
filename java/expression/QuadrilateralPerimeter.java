package expression;

public class QuadrilateralPerimeter extends AbstractBinary{
    public QuadrilateralPerimeter(FullExpression left, FullExpression right) {
        super(left, right);
    }

    @Override
    public int eval(int a, int b) {
        return (a + b) * 2;
    }

    @Override
    public String getOperatorStr() {
        return "▯";
    }
}
