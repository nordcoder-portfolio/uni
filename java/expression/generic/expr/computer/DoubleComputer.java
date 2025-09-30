package expression.generic.expr.computer;

public class DoubleComputer implements Computer<Double>{
    @Override
    public Double add(Double a, Double b) {
        return a + b;
    }

    @Override
    public Double subtract(Double a, Double b) {
        return a - b;
    }

    @Override
    public Double multiply(Double a, Double b) {
        return a * b;
    }

    @Override
    public Double divide(Double a, Double b) {
        return a / b;
    }

    @Override
    public Double negate(Double a) {
        return -a;
    }

    @Override
    public Double parseString(String s) {
        return Double.parseDouble(s);
    }

    @Override
    public Double valueFromInt(int a) {
        return (double) a;
    }
}
