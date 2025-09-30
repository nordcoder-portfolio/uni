package expression.exceptions;

import java.util.Arrays;

public class test {
    public static void main(String[] args) {
        try {
            System.out.println(new ExpressionParser().parse("10 20"));
        } catch (Exception e) {
            System.out.println(Arrays.toString(e.getStackTrace()));
        }

    }
}
