package expression.exceptions;

import expression.exceptions.CharSource;

public class BaseParser {
    protected static final char END = '\0';
    private CharSource source;
    private char currentChar;

    protected BaseParser() {}

    protected char take() {
        final char result = currentChar;
        currentChar = source.hasNext() ? source.next() : END;
        return result;
    }

    protected char peek() {
        return currentChar;
    }

    protected void skipWhitespace() {
        while (Character.isWhitespace(currentChar)) {
            take();
        }
    }

    protected void setSource(String s) {
        source = new CharSource(s);
        take();
    }

    protected String parseByType(char charType) {
        StringBuilder sb = new StringBuilder();
        while (checkChar(charType, (peek()))) {
            sb.append(take());
        }
        return sb.toString();
    }

    protected boolean checkChar(char charType, char c) {
        if (charType == 'd') {
            return Character.isDigit(c);
        } else if (charType == 'l') {
            return Character.isLetter(c);
        }
        return false;
    }
}
