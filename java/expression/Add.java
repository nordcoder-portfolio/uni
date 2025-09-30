package expression;

public class Add extends AbstractBinary {
    public Add(FullExpression left, FullExpression right) {
        super(left, right);
    }

    @Override
    public int eval(int a, int b) {
        return a + b;
    }

    @Override
    String getOperatorStr() {
        return "+";
    }
}
