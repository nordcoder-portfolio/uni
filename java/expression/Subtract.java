package expression;

public class Subtract extends AbstractBinary {
    public Subtract(FullExpression left, FullExpression right) {
        super(left, right);
    }

    @Override
    public int eval(int a, int b) {
        return a - b;
    }

    @Override
    String getOperatorStr() {
        return "-";
    }
}
