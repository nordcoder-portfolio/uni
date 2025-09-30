package expression.exceptions;

import expression.*;

import java.util.Map;

public class ExpressionParser extends BaseParser implements TripleParser {
    private String currentToken;
    private final String OPERATORS = "+-*/∛◣▯";
    private final String UNARY_OPERATORS = "-∛";
    private final int PRIM_LEVEL = 3;
    private final Map<Integer, String> levelToOperation = Map.of(
            0,"◣▯",
            1, "+-",
            2, "*/"
    );

    private int parensCounter = 0;

    public ExpressionParser() {
        super();
    }

    @Override
    public TripleExpression parse(String expression) throws Exception {
        parensCounter = 0;
        setSource(expression);
        FullExpression res = abstractLevel(0);

        if (parensCounter != 0) {
            throw new ParserException("parens issue: balance = " + parensCounter);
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
                throw new ParserException("invalid expression: " + currentToken);
            }
        } else if (ch != END) {
            throw new ParserException("bad symbol: " + ch);
        }

        if (parsePrim && (("+/*)◣▯".contains(currentToken)) || ch==END)) {
            throw new ParserException("missing number / variable, found: " + (ch == END ? "nothing" : currentToken));
        } else if (!parsePrim && !"+-*/)◣▯".contains(currentToken) && ch!=END) {
            throw new ParserException("missing operator, found: " + currentToken);
        }
    }

    private boolean isParenthesis(char ch) {
        if (ch == '(' || ch == ')') {
            parensCounter += (ch == '(' ? 1 : -1);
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

    private FullExpression nextLevel(int level) throws Exception {
        return level + 1 == PRIM_LEVEL ? prim() : abstractLevel(level + 1);
    }

    private boolean isOperatorOnRightLevel(int level, String operator) {
        return levelToOperation.get(level).contains(operator);
    }

    private FullExpression getTerm(String op, int level, FullExpression left) throws Exception {
        return switch (op) {
            case "+" -> new CheckedAdd(left, nextLevel(level));
            case "-" -> new CheckedSubtract(left, nextLevel(level));
            case "*" -> new CheckedMultiply(left, nextLevel(level));
            case "/" -> new CheckedDivide(left, nextLevel(level));
            case "◣" -> new CheckedRightTriangleArea(left, nextLevel(level));
            case "▯" -> new CheckedQuadrilateralPerimeter(left, nextLevel(level));
            default -> new Const(0);
        };
    }

    private FullExpression abstractLevel(int level) throws Exception {
        FullExpression left = nextLevel(level);

        while (true) {
            if (isOperatorOnRightLevel(level, currentToken)) {
                left = getTerm(currentToken, level, left);
            } else {
                return left;
            }
        }
    }

    private FullExpression prim() throws Exception {
        parseNext(true);
        FullExpression res;
        if (currentToken.equals("(")) {
            res = abstractLevel(0);
            if (!currentToken.equals(")")) {
                throw new ParserException("expected ')', found: " + currentToken);
            }
        } else if (isNumber()) {
            try {
                res = new Const(Integer.parseInt(currentToken));
            } catch (NumberFormatException e) {
                throw new ParserException("integer overflow for string: " + currentToken);
            }
        } else if (UNARY_OPERATORS.contains(currentToken)) {
            return unaryOp();
        } else {
            res = new Variable(currentToken);
        }

        parseNext(false);
        return res;
    }

    private FullExpression unaryOp() throws Exception {
        return switch (currentToken) {
            case "-" -> new CheckedNegate(prim());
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
