package expression;

import java.util.Objects;

public abstract class AbstractBinary implements FullExpression {
    private final FullExpression left;
    private final FullExpression right;

    public AbstractBinary(FullExpression left, FullExpression right) {
        this.left = left;
        this.right = right;
    }

    abstract int eval(int a, int b);
    abstract String getOperatorStr();

    @Override
    public int evaluate(int x) {
        return eval(left.evaluate(x), right.evaluate(x));
    }

    @Override
    public int evaluate(int x, int y, int z) {
        return eval(left.evaluate(x,y,z), right.evaluate(x,y,z));
    }

    @Override
    public String toString() {
        return "(" + left.toString() + " " + getOperatorStr() + " " + right.toString() + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AbstractBinary that = (AbstractBinary) o;
        return Objects.equals(left, that.left) && Objects.equals(right, that.right);
    }

    @Override
    public int hashCode() {
        return Objects.hash(left, right, getOperatorStr());
    }
}
