package expression.parser;

import expression.*;

import java.util.Map;

public class ExpressionParser extends BaseParser implements TripleParser {
    private String currentToken;
    private final String OPERATORS = "+-*/∛";
    private final String UNARY_OPERATORS = "-∛";
    private final int PRIM_LEVEL = 2;
    private final Map<Integer, String> levelToOperation = Map.of(
            0, "+-",
            1, "*/"
    );

    public ExpressionParser() {
        super();
    }

    @Override
    public TripleExpression parse(String expression) {
        setSource(expression);
        return abstractLevel(0);
    }

    private void parseNext(boolean parsePrim) {
        skipWhitespace();
        char ch = take();

        if (ch == '-') {
            currentToken = parsePrim ? ch + parseNum() : "-";
        } else if (isParenthesis(ch) || isOperator(ch)) {
            currentToken = Character.toString(ch);
        } else if (Character.isDigit(ch)) {
            currentToken = ch + parseNum();
        } else {
            currentToken = ch + parseVariable();
        }

    }

    private boolean isParenthesis(char ch) {
        return ch == '(' || ch == ')';
    }

    private boolean isOperator(char ch) {
        return OPERATORS.contains(Character.toString(ch));
    }

    private String parseNum() {
        return parseByType('d');
    }

    private String parseVariable() {
        return parseByType('l');
    }

    private FullExpression nextLevel(int level) {
        return level + 1 == PRIM_LEVEL ? prim() : abstractLevel(level + 1);
    }

    private boolean isOperatorOnRightLevel(int level, String operator) {
        return levelToOperation.get(level).contains(operator);
    }

    private FullExpression getTerm(String op, int level, FullExpression left) {
        return switch (op) {
            case "+" -> new Add(left, nextLevel(level));
            case "-" -> new Subtract(left, nextLevel(level));
            case "*" -> new Multiply(left, nextLevel(level));
            case "/" -> new Divide(left, nextLevel(level));
            default -> new Const(0);
        };
    }

    private FullExpression abstractLevel(int level) {
        FullExpression left = nextLevel(level);

        while (true) {
            if (isOperatorOnRightLevel(level, currentToken)) {
                left = getTerm(currentToken, level, left);
            } else {
                return left;
            }
        }
    }

    private FullExpression prim() {
        parseNext(true);
        FullExpression res;
        if (currentToken.equals("(")) {
            res = abstractLevel(0);
        } else if (isNumber()) {
            res = new Const(Integer.parseInt(currentToken));
        } else if (UNARY_OPERATORS.contains(currentToken)) {
            return unaryOp();
        }  else {
            res = new Variable(currentToken);
        }

        parseNext(false);
        return res;
    }

    private FullExpression unaryOp() {
        return switch (currentToken) {
            case "-" -> new Negate(prim());
            case "∛" -> new Cbrt(prim());
            default -> new Const(0);
        };
    }


    private boolean isNumber() {
        if (!((currentToken.charAt(0) == '-' && currentToken.length() > 1) || Character.isDigit(currentToken.charAt(0)))) {
            return false;
        }
        for (int i = 1; i < currentToken.length(); i++) {
            if (!Character.isDigit(currentToken.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
