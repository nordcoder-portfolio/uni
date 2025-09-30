package expression;

public class Divide extends AbstractBinary {
    public Divide(FullExpression left, FullExpression right) {
        super(left, right);
    }

    @Override
    public int eval(int a, int b) {
        return a / b;
    }

    @Override
    String getOperatorStr() {
        return "/";
    }
}
