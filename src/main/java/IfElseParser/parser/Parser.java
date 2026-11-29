package IfElseParser.parser;

import java.util.ArrayList;
import java.util.List;

public class Parser {
    private final String text;
    private int position;
    private int line = 1;
    private int column = 1;
    private final List<ParseError> errors = new ArrayList<>();

    private enum RecoveryContext {
        COMPARISON,
        CONDITION,
        FIRST_ASSIGNMENT,
        SECOND_ASSIGNMENT
    }

    private String[] continuations(RecoveryContext context) {
        return switch (context) {
            case COMPARISON -> new String[]{"&&", "||", ")", "{"};
            case CONDITION -> new String[]{")", "{"};
            case FIRST_ASSIGNMENT -> new String[]{"}", "else"};
            case SECOND_ASSIGNMENT -> new String[]{"}"};
        };
    }

    public Parser(String text) {
        this.text = text;
        this.position = 0;
    }

    private void neutralize(String message, int errorLine, int errorColumn, String q, String... boundaries) {
        errors.add(new ParseError(message, errorLine, errorColumn, q));

        if (q.isEmpty()) {
            recoverTo(boundaries);
        }
    }


    private boolean hasMore() {
        return position < text.length();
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


    private boolean match(String expected) {
        skipWhitespace();

        if (text.startsWith(expected, position)) {
            for (int i = 0; i < expected.length(); i++) {
                advance();
            }
            return true;
        }

        return false;
    }

    private void expect(String expected) {
        int savedPosition = position;
        int savedLine = line;
        int savedColumn = column;

        if (!match(expected)) {
            position = savedPosition;
            line = savedLine;
            column = savedColumn;

            throw syntaxError("Expected: " + expected);
        }
    }


    private void condition() {
        andExpr();

        while (match("||")) {
            andExpr();
        }
    }

    private void compareOp() {
        if (match(">=") || match("<=") ||
                match("==") || match("!=") ||
                match(">") || match("<")) {
            return;
        }

        throw syntaxError("Expected comparison operator");
    }

    private boolean isLetter(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    private boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private void digit() {
        if (!hasMore() || !isDigit(current())) {
            throw syntaxError("Expected digit");
        }

        advance();
    }

    private void letter() {
        if (!hasMore() || !isLetter(current())) {
            throw syntaxError("Expected letter");
        }

        advance();
    }

    private void identifier() {
        skipWhitespace();
        letter();
        idTail();
    }

    private void idTail() {
        while (hasMore() && (isLetter(current()) || isDigit(current()))) {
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


    private void value() {
        skipWhitespace();

        if (!hasMore()) {
            throw syntaxError("Expected value");
        }

        char c = current();

        if (isLetter(c)) {
            identifier();
        } else if (isDigit(c) || c == '-') {
            number();
        } else {
            throw syntaxError("Expected identifier or number");
        }
    }



    private void comparison() {
        value();

        try {
            compareOp();
        } catch (IllegalArgumentException e) {
            skipWhitespace();

            if (atComparisonBoundary()) {
                throw e;
            }

            if (isLetter(current()) || isDigit(current()) || current() == '-') {
                errors.add(new ParseError(
                        "Expected: comparison operator", line, column
                ));
            } else {
                errors.add(new ParseError(
                        "Unexpected character: " + current(), line, column
                ));

                recoverTo(">=", "<=", "==", "!=", ">", "<", "&&", "||", ")", "{");

                if (atComparisonBoundary()) {
                    return;
                }

                compareOp();
            }
        }

        if (atComparisonBoundary()) {
            errors.add(new ParseError("Expected: value", line, column, "0"));
            return;
        }

        value();
    }


    private void andExpr() {
        comparisonWithRecovery();

        while (match("&&")) {
            comparisonWithRecovery();
        }
    }


    private void assignment(boolean firstBranch) {
        identifier();
        expectEqualsWithRecovery();

        int valueLine = line;
        int valueColumn = column;

        skipWhitespace();

        if (!hasMore() || current() == ';' || current() == '}' || (firstBranch && isElseBranchStart())) {
            neutralize("Expected: value", valueLine, valueColumn, "0");
        } else {
            value();
        }


        if (firstBranch) {
            expectOrInsert(";", "}", "else");
        } else {
            expectOrInsert(";", "}");
        }

    }

    private void assignmentWithRecovery(boolean firstBranch) {
        skipWhitespace();

        if ((hasMore() && current() == '}') ||
                (firstBranch && isElseBranchStart())) {
            errors.add(new ParseError("Expected: assignment", line, column));
            return;
        }

        try {
            assignment(firstBranch);
        } catch (IllegalArgumentException e) {
            RecoveryContext context = firstBranch
                    ? RecoveryContext.FIRST_ASSIGNMENT : RecoveryContext.SECOND_ASSIGNMENT;

            neutralize(e.getMessage(), line, column, "", continuations(context));
        }
    }



    private void conditionWithRecovery() {
        try {
            condition();
        } catch (IllegalArgumentException e) {
            neutralize(e.getMessage(), line, column, "", continuations(RecoveryContext.CONDITION));
        }
    }



    private void ifElse() {
        expectKeyword("if");
        expect("(");
        conditionWithRecovery();
        expectOrInsert(")", "{");
        expect("{");

        assignmentWithRecovery(true);

        expectOrInsert("}", "else");
        expectKeyword("else");
        expect("{");

        assignmentWithRecovery(false);

        expectOrInsert("}");
    }

    public List<ParseError> analyze() {
        position = 0;
        line = 1;
        column = 1;
        errors.clear();

        try {
            ifElse();
            skipWhitespace();

            if (hasMore()) {
                throw syntaxError("Unexpected characters");
            }
        } catch (IllegalArgumentException e) {
            errors.add(new ParseError(e.getMessage(), line, column));
        }

        return List.copyOf(errors);
    }

    private IllegalArgumentException syntaxError(String message) {
        return new IllegalArgumentException(message);
    }



    private void expectOrInsert(String expected, String... nextTokens) {
        int errorLine = line;
        int errorColumn = column;

        if (match(expected)) {
            return;
        }

        if (!hasMore() && (expected.equals(";") || expected.equals("}"))) {
            neutralize("Expected: " + expected, errorLine, errorColumn, expected);
            return;
        }

        for (String next : nextTokens) {
            boolean found = next.equals("else")
                    ? isElseBranchStart()
                    : text.startsWith(next, position);

            if (found) {
                neutralize("Expected: " + expected, errorLine, errorColumn, expected);
                return;
            }
        }

        if (hasMore()) {
            errors.add(new ParseError(
                    "Unexpected character: " + current(), line, column
            ));

            String[] boundaries = new String[nextTokens.length + 1];
            boundaries[0] = expected;
            System.arraycopy(nextTokens, 0, boundaries, 1, nextTokens.length);

            recoverTo(boundaries);

            if (match(expected)) {
                return;
            }

            for (String next : nextTokens) {
                boolean found = next.equals("else")
                        ? isElseBranchStart()
                        : text.startsWith(next, position);

                if (found) {
                    neutralize("Expected: " + expected, line, column, expected);
                    return;
                }
            }

            if (!hasMore() && (expected.equals(";") || expected.equals("}"))) {
                neutralize("Expected: " + expected, line, column, expected);
                return;
            }
        }

        throw syntaxError("Expected: " + expected);
    }




    private boolean isElse() {
        if (!text.startsWith("else", position)) {
            return false;
        }

        int end = position + 4;

        return (position == 0 || !isLetter(text.charAt(position - 1)) &&
                        !isDigit(text.charAt(position - 1))) && (end == text.length() ||
                        !isLetter(text.charAt(end)) && !isDigit(text.charAt(end)));
    }

    private void expectKeyword(String keyword) {
        skipWhitespace();

        int end = position + keyword.length();

        if (!text.startsWith(keyword, position) ||
                (end < text.length() &&
                        (isLetter(text.charAt(end)) || isDigit(text.charAt(end))))) {
            throw syntaxError("Expected: " + keyword);
        }

        for (int i = 0; i < keyword.length(); i++) {
            advance();
        }
    }


    private void expectEqualsWithRecovery() {
        int errorLine = line;
        int errorColumn = column;

        if (match("=")) {
            return;
        }

        if (hasMore() &&
                (isLetter(current()) ||
                        isDigit(current()) ||
                        current() == '-')) {

            neutralize("Expected: =", errorLine, errorColumn, "=");
            return;
        }

        throw syntaxError("Expected: =");
    }


    private boolean atComparisonBoundary() {
        skipWhitespace();

        return !hasMore()
                || text.startsWith("&&", position)
                || text.startsWith("||", position)
                || current() == ')'
                || current() == '{';
    }

    private boolean isElseBranchStart() {
        if (!isElse()) {
            return false;
        }

        int next = position + 4;

        while (next < text.length() &&
                Character.isWhitespace(text.charAt(next))) {
            next++;
        }

        return next < text.length() && text.charAt(next) == '{';
    }


    private void comparisonWithRecovery() {
        try {
            comparison();
        } catch (IllegalArgumentException e) {
            neutralize(e.getMessage(), line, column, "", continuations(RecoveryContext.COMPARISON));
        }
    }



    private void recoverTo(String... boundaries) {
        while (hasMore()) {
            skipWhitespace();

            if (!hasMore()) {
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
        }
    }


}
