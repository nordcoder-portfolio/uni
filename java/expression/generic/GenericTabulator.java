package expression.generic;

import expression.generic.expr.GExpression;
import expression.generic.expr.computer.BigIntComputer;
import expression.generic.expr.computer.Computer;
import expression.generic.expr.computer.DoubleComputer;
import expression.generic.expr.computer.IntegerComputer;
import expression.generic.parser.ExpressionParser;

public class GenericTabulator implements Tabulator {
    private int x1, x2, y1, y2, z1, z2;

    @Override
    public Object[][][] tabulate(String mode, String expression, int x1, int x2, int y1, int y2, int z1, int z2) throws Exception {
        setFields(x1, x2, y1, y2, z1, z2);
        return tabulateImpl(getComputer(mode), expression);
    }

    private Computer<?> getComputer(String mode) {
        return switch (mode) {
            case "i" -> new IntegerComputer();
            case "bi" -> new BigIntComputer();
            case "d" -> new DoubleComputer();
            default -> null;
        };
    }

    private <T extends Number> Object[][][] tabulateImpl(Computer<T> computer, String expression) throws Exception {
        Object[][][] result = new Object[calcSizeX()][calcSizeY()][calcSizeZ()];
        GExpression<T> expr = new ExpressionParser<>(computer).parse(expression);
        fillGrid(result, expr, computer);
        return result;
    }

    private <T extends Number> void fillGrid(Object[][][] result, GExpression<T> expr, Computer<T> computer) {
        for (int i = 0; i < calcSizeX(); i++) {
            for (int j = 0; j < calcSizeY(); j++) {
                for (int k = 0; k < calcSizeZ(); k++) {
                    result[i][j][k] = evaluateOrNull(expr, computer, x1 + i, y1 + j, z1 + k);
                }
            }
        }
    }

    private <T extends Number> Object evaluateOrNull(GExpression<T> expr, Computer<T> computer, int x, int y, int z) {
        try {
            return expr.evaluate(
                    computer.valueFromInt(x),
                    computer.valueFromInt(y),
                    computer.valueFromInt(z)
            );
        } catch (Exception e) {
            return null;
        }
    }

    private void setFields(int x1, int x2, int y1, int y2, int z1, int z2) {
        this.x1 = x1; this.x2 = x2;
        this.y1 = y1; this.y2 = y2;
        this.z1 = z1; this.z2 = z2;
    }

    private int calcSizeX() {
        return calcSize(x1, x2);
    }

    private int calcSizeY() {
        return calcSize(y1, y2);
    }

    private int calcSizeZ() {
        return calcSize(z1, z2);
    }

    private int calcSize(int a, int b) {
        return b - a + 1;
    }
}
