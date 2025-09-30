package expression.generic.expr.computer;

import java.math.BigInteger;

public class BigIntComputer implements Computer<BigInteger>{
    @Override
    public BigInteger add(BigInteger a, BigInteger b) {
        return a.add(b);
    }

    @Override
    public BigInteger subtract(BigInteger a, BigInteger b) {
        return a.subtract(b);
    }

    @Override
    public BigInteger multiply(BigInteger a, BigInteger b) {
        return a.multiply(b);
    }

    @Override
    public BigInteger divide(BigInteger a, BigInteger b) {
        return a.divide(b);
    }

    @Override
    public BigInteger negate(BigInteger a) {
        return a.negate();
    }

    @Override
    public BigInteger parseString(String s) {
        return new BigInteger(s);
    }

    @Override
    public BigInteger valueFromInt(int a) {
        return BigInteger.valueOf(a);
    }
}
