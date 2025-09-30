package expression.generic.parser;

public class CharSource {
    private final String source;
    private int position = 0;

    public CharSource(String source) {
        this.source = source;
    }

    public boolean hasNext() {
        return position < source.length();
    }

    public char next() {
        return source.charAt(position++);
    }
}
