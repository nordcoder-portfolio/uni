package expression;

public class Multiply extends AbstractBinary {
    public Multiply(FullExpression left, FullExpression right) {
        super(left, right);
    }

    @Override
    public int eval(int a, int b) {
        return a * b;
    }

    @Override
    String getOperatorStr() {
        return "*";
    }
}
