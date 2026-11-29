package IfElseParser.parser;

import java.util.ArrayList;
import java.util.List;

public class Parser {
    private final String text;
    private int position;
    private int line = 1;
    private int column = 1;
    private final List<ParseError> errors = new ArrayList<>();

    public Parser(String text) {
        this.text = text;
    }

    private void ifElse() {
        expectOrInsert("if", "(", ")", "{", "else");

        expectOrInsert("(", ")", "{", "else");

        condition();

        expectOrInsert(")", "{", "else");

        if (isElseBranchStart()) {
            neutralize(
                    "Expected: first branch",
                    line, column, "{x=0;}"
            );
        } else {
            expectOrInsert("{", "=", ";", "}", "else");
            assignment(true);
            expectOrInsert("}", "else");
        }

        expectOrInsert("else", "{", "}");

        expectOrInsert("{", "=", ";", "}");

        assignment(false);

        expectOrInsert("}");
    }

    private void condition() {
        andExpr();

        while (match("||")) {
            andExpr();
        }
    }

    private void andExpr() {
        comparisonWithRecovery();

        while (match("&&")) {
            comparisonWithRecovery();
        }
    }


    private void comparison() {
        String[] boundaries = {
                ">=", "<=", "==", "!=", ">", "<",
                "&&", "||", ")", "{", "else"
        };

        try {
            value();
        } catch (IllegalArgumentException e) {
            neutralize(e.getMessage(), line, column, "", boundaries);

            if (atComparisonBoundary()) {
                return;
            }
        }

        if (!compareOp()) {
            if (atComparisonBoundary()) {
                throw new IllegalArgumentException("Expected comparison operator");
            }

            int startPosition = position;
            int startLine = line;
            int startColumn = column;

            char first = current();

            recoverTo(boundaries);

            boolean atBoundary = atComparisonBoundary();

            if (atBoundary && canStartValue(first)) {
                position = startPosition;
                line = startLine;
                column = startColumn;

                neutralize("Expected: comparison operator", line, column, "==");
            } else {
                reportUnexpectedSequence(startPosition, startLine, startColumn);

                if (atBoundary) {
                    return;
                }

                compareOp();
            }
        }

        if (atComparisonBoundary()) {
            neutralize("Expected: value", line, column, "0");
            return;
        }

        value();
    }

    private boolean compareOp() {
        return match(">=") || match("<=") || match("==") || match("!=")
                || match(">") || match("<");
    }

    private void assignment(boolean firstBranch) {
        skipWhitespace();

        if ((hasMore() && current() == '}') || (firstBranch && isElseBranchStart())) {
            errors.add(new ParseError("Expected: assignment", line, column));
            return;
        }

        String[] identifierBoundaries = firstBranch ? new String[]{"=", ";", "}", "else"} : new String[]{"=", ";", "}"};

        String[] valueBoundaries = firstBranch ? new String[]{";", "}", "else"} : new String[]{";", "}"};

        String[] assignmentBoundaries = firstBranch ? new String[]{"}", "else"} : new String[]{"}"};

        try {
            identifier();
        } catch (IllegalArgumentException e) {
            neutralize(e.getMessage(), line, column, "", identifierBoundaries);

            if (!matchesRequired("=")) {
                match(";");
                return;
            }
        }

        try {
            expectOrInsert("=", valueBoundaries);
        } catch (IllegalArgumentException e) {
            neutralize(e.getMessage(), line, column, "", assignmentBoundaries);
            return;
        }

        int valueLine = line;
        int valueColumn = column;

        skipWhitespace();

        if (!hasMore() || current() == ';' || current() == '}' || (firstBranch && isElseBranchStart())) {
            neutralize("Expected: value", valueLine, valueColumn, "0");
        } else {
            try {
                value();
            } catch (IllegalArgumentException e) {
                neutralize(e.getMessage(), line, column, "", valueBoundaries);
            }
        }

        expectOrInsert(";", assignmentBoundaries);
    }


    private void value() {
        skipWhitespace();

        if (!hasMore()) {
            throw new IllegalArgumentException("Expected value");
        }

        char c = current();

        if (isLetter(c)) {
            identifier();
        } else if (isDigit(c) || c == '-') {
            number();
        } else {
            throw new IllegalArgumentException("Expected identifier or number");
        }
    }

    private void identifier() {
        skipWhitespace();

        if (matchesRequired("if")) {
            throw new IllegalArgumentException("Reserved keyword: if");
        }

        if (matchesRequired("else")) {
            throw new IllegalArgumentException("Reserved keyword: else");
        }

        letter();
        idTail();
    }

    private void idTail() {
        while (hasMore() && isIdentifierChar(current())) {
            advance();
        }
    }


    private void number() {
        skipWhitespace();
        sign();
        digit();
        numTail();
    }

    private void sign() {
        if (hasMore() && current() == '-') {
            advance();
        }
    }

    private void numTail() {
        while (hasMore() && isDigit(current())) {
            advance();
        }
    }

    private void digit() {
        if (!hasMore() || !isDigit(current())) {
            throw new IllegalArgumentException("Expected digit");
        }

        advance();
    }

    private void letter() {
        if (!hasMore() || !isLetter(current())) {
            throw new IllegalArgumentException("Expected letter");
        }

        advance();
    }





    private void comparisonWithRecovery() {
        try {
            comparison();
        } catch (IllegalArgumentException e) {
            neutralize(e.getMessage(), line, column, "", "&&", "||", ")", "{", "else");
        }
    }

    private void reportUnexpectedSequence(int startPosition, int startLine, int startColumn) {
        String skipped = text.substring(startPosition, position).stripTrailing();

        String message = skipped.length() == 1
                ? "Unexpected character: " + skipped : "Unexpected characters: " + skipped;

        errors.add(new ParseError(message, startLine, startColumn));
    }


    private void expectOrInsert(String expected, String... nextTokens) {
        int errorLine = line;
        int errorColumn = column;

        if (match(expected)) {
            return;
        }

        int startPosition = position;
        int startLine = line;
        int startColumn = column;
        String message = "Expected: " + expected;

        recoverTo(nextTokens, expected);

        boolean keyword = expected.equals("if") || expected.equals("else");
        if (keyword && !matchesRequired(expected)) {
            if (!hasMore()) {
                position = startPosition;
                line = startLine;
                column = startColumn;
                throw new IllegalArgumentException(message);
            }

            neutralize(message, startLine, startColumn, expected);
            return;
        }


        char first = startPosition < text.length() ? text.charAt(startPosition) : '\0';
        boolean canRestore = switch (expected) {
            case "(" -> hasMore() && canStartValue(first);
            case "{" -> hasMore() && isLetter(first);
            case "=" -> canStartValue(first);
            default -> false;
        };

        if (position > startPosition && !matchesRequired(expected) && canRestore) {
            position = startPosition;
            line = startLine;
            column = startColumn;

            neutralize(message, errorLine, errorColumn, expected);
            return;
        }

        if (position > startPosition) {
            reportUnexpectedSequence(startPosition, startLine, startColumn);

            errorLine = line;
            errorColumn = column;
        }

        if (match(expected)) {
            return;
        }

        if (hasMore() || expected.equals(";") || expected.equals("}")) {
            neutralize(message, errorLine, errorColumn, expected);
            return;
        }

        throw new IllegalArgumentException(message);
    }



    private void neutralize(String message, int errorLine, int errorColumn, String q, String... boundaries) {
        errors.add(new ParseError(message, errorLine, errorColumn, q));

        if (q.isEmpty()) {
            recoverTo(boundaries);
        }
    }

    private void recoverTo(String... boundaries) {
        recoverTo(boundaries, null);
    }

    private void recoverTo(String[] boundaries, String expected) {
        skipWhitespace();

        while (hasMore()) {
            if (expected != null && matchesRequired(expected)) {
                return;
            }

            for (String boundary : boundaries) {
                boolean found = boundary.equals("else")
                        ? isElseBranchStart()
                        : text.startsWith(boundary, position);

                if (found) {
                    return;
                }
            }

            advance();
            skipWhitespace();
        }
    }
    private boolean atComparisonBoundary() {
        skipWhitespace();

        return !hasMore()
                || text.startsWith("&&", position)
                || text.startsWith("||", position)
                || current() == ')'
                || current() == '{'
                || isElseBranchStart();
    }

    private boolean isElseBranchStart() {
        if (!matchesRequired("else")) {
            return false;
        }

        int next = position + 4;

        while (next < text.length()
                && Character.isWhitespace(text.charAt(next))) {
            next++;
        }

        return next < text.length()
                && text.charAt(next) == '{';
    }




    private boolean hasMore() {
        return position < text.length();
    }

    private boolean match(String expected) {
        skipWhitespace();

        if (!matchesRequired(expected)) {
            return false;
        }

        for (int i = 0; i < expected.length(); i++) {
            advance();
        }

        return true;
    }

    private boolean matchesRequired(String expected) {
        if (!text.startsWith(expected, position)) {
            return false;
        }

        if (!expected.equals("if") && !expected.equals("else")) {
            return true;
        }

        int end = position + expected.length();

        boolean leftBoundary = (position == 0) || (!isIdentifierChar(text.charAt(position - 1)));
        boolean rightBoundary = (end == text.length()) || (!isIdentifierChar(text.charAt(end)));

        return leftBoundary && rightBoundary;
    }

    private char current() {
        return text.charAt(position);
    }

    private void advance() {
        char c = current();
        position++;

        if (c == '\n') {
            line++;
            column = 1;
        } else if (c != '\r') {
            column++;
        }
    }

    private void skipWhitespace() {
        while (hasMore()) {
            char c = current();

            if (c != ' ' && c != '\t' && c != '\n' && c != '\r') {
                break;
            }

            advance();
        }
    }

    private boolean isLetter(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    private boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private boolean isIdentifierChar(char c) {return isLetter(c) || isDigit(c);}

    private boolean canStartValue(char c) {return isIdentifierChar(c) || c == '-';}

    public List<ParseError> analyze() {
        position = 0;
        line = 1;
        column = 1;
        errors.clear();

        try {
            ifElse();
            skipWhitespace();

            if (hasMore()) {
                throw new IllegalArgumentException("Unexpected characters");
            }
        } catch (IllegalArgumentException e) {
            errors.add(new ParseError(e.getMessage(), line, column));
        }

        return List.copyOf(errors);
    }
}
