package expression;

public class Cbrt extends AbstractUnary{
    public Cbrt(FullExpression expr) {
        super(expr);
    }

    @Override
    int eval(int a) {
        return (int) Math.cbrt(a);
    }

    @Override
    String getOperatorStr() {
        return "∛";
    }
}
