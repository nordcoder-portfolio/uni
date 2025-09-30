package expression.generic.parser;

import expression.generic.expr.*;
import expression.generic.expr.computer.Computer;

import java.util.Map;
import java.util.Stack;

public class ExpressionParser<T extends Number> extends BaseParser {
    private String currentToken;
    private final String OPERATORS = "+-*/";
    private final String UNARY_OPERATORS = "-";
    private final String OPEN_PARENS = "({[";
    private final String CLOSE_PARENS = ")}]";
    private final int PRIM_LEVEL = 2;
    private final Map<Integer, String> levelToOperation = Map.of(
            0, "+-",
            1, "*/"
    );

    private final Computer<T> computer;

    private int parensCounter = 0;

    private Stack<String> parensStack;

    public ExpressionParser(Computer<T> computer) {
        super();
        this.computer = computer;
    }

    public GExpression<T> parse(String expression) throws Exception {
        parensCounter = 0;
        setSource(expression);
        parensStack = new Stack<>();
        GExpression<T> res = abstractLevel(0);

        if (parensCounter != 0) {
            throw new Exception("parens issue: balance = " + parensCounter);
        }

        return res;
    }

    private void parseNext(boolean parsePrim) throws Exception {
        skipWhitespace();
        char ch = take();

        if (ch == '-') {
            currentToken = parsePrim ? ch + parseNum() : "-";
        } else if (isParenthesis(ch) || isOperator(ch)) {
            currentToken = Character.toString(ch);
        } else if (Character.isDigit(ch)) {
            currentToken = ch + parseNum();
        } else if (Character.isLetter(ch)) {
            currentToken = ch + parseTextToken();
            char lastChar = currentToken.charAt(currentToken.length() - 1);
            if (!(lastChar == 'x' || lastChar == 'y' || lastChar == 'z')) {
                throw new Exception("invalid expression: " + currentToken);
            }
        } else if (ch != END) {
            throw new Exception("bad symbol: " + ch);
        }

        if (parsePrim && (("+/*)}]".contains(currentToken)) || ch == END)) {
            throw new Exception("missing number / variable, found: " + (ch == END ? "nothing" : currentToken));
        } else if (!parsePrim && !"+-*/)}]".contains(currentToken) && ch != END) {
            throw new Exception("missing operator, found: " + currentToken);
        }
    }

    private boolean isParenthesis(char ch) {
        if (OPEN_PARENS.contains(Character.toString(ch)) || CLOSE_PARENS.contains(Character.toString(ch))) {
            parensCounter += (OPEN_PARENS.contains(Character.toString(ch)) ? 1 : -1);
            return true;
        }
        return false;
    }

    private boolean isOperator(char ch) {
        return OPERATORS.contains(Character.toString(ch));
    }

    private String parseNum() {
        return parseByType('d');
    }

    private String parseTextToken() {
        return parseByType('l');
    }

    private GExpression<T> nextLevel(int level) throws Exception {
        return level + 1 == PRIM_LEVEL ? prim() : abstractLevel(level + 1);
    }

    private boolean isOperatorOnRightLevel(int level, String operator) {
        return levelToOperation.get(level).contains(operator);
    }

    private GExpression<T> getTerm(String op, int level, GExpression<T> left) throws Exception {
        return switch (op) {
            case "+" -> new GAdd<>(left, nextLevel(level), computer);
            case "-" -> new GSubtract<>(left, nextLevel(level), computer);
            case "*" -> new GMultiply<>(left, nextLevel(level), computer);
            case "/" -> new GDivide<>(left, nextLevel(level), computer);
            default -> new GConst<>(null);
        };
    }

    private GExpression<T> abstractLevel(int level) throws Exception {
        GExpression<T> left = nextLevel(level);

        while (true) {
            if (isOperatorOnRightLevel(level, currentToken)) {
                left = getTerm(currentToken, level, left);
            } else {
                return left;
            }
        }
    }

    private GExpression<T> prim() throws Exception {
        parseNext(true);
        GExpression<T> res;
        if (OPEN_PARENS.contains(currentToken)) {
            parensStack.add(currentToken);
            res = abstractLevel(0);
            if (!currentToken.equals(Character.toString(CLOSE_PARENS.charAt(OPEN_PARENS.indexOf(parensStack.pop()))))) {
                throw new Exception("wrong parenthesis: " + currentToken);
            }
        } else if (isNumber()) {
            res = new GConst<>(computer.parseString(currentToken));
        } else if (UNARY_OPERATORS.contains(currentToken)) {
            return unaryOp();
        } else {
            res = new GVariable<>(currentToken);
        }

        parseNext(false);
        return res;
    }

    private GExpression<T> unaryOp() throws Exception {
        return switch (currentToken) { // for extension
            case "-" -> new GNegate<>(prim(), computer);
            default -> new GConst<>(null);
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
