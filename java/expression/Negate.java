package expression;

public class Negate extends AbstractUnary {
    public Negate(FullExpression expr) {
        super(expr);
    }

    @Override
    public int eval(int a) {
        return -a;
    }

    @Override
    String getOperatorStr() {
        return "-";
    }
}
