package net.pearl.core.calc;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Small math expression evaluator. Loader-free, so it can be reused anywhere.
 *
 * Supports: + - * / % ^, parentheses, unary minus, constants (pi, e),
 * and functions: sqrt, abs, sin, cos, tan, log (base 10), ln, floor, ceil, round, fact.
 * Factorial: postfix n! or fact(n), whole numbers 0-20 only (so results stay exact and short).
 */
public final class Calc {
    private final String src;
    private int pos;

    private Calc(String src) {
        this.src = src;
    }

    public static double eval(String expression) {
        Calc c = new Calc(expression);
        double value = c.parseExpression();
        c.skipSpaces();
        if (c.pos < c.src.length()) {
            throw new CalcException("Unexpected '" + c.src.charAt(c.pos) + "' at position " + (c.pos + 1));
        }
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new CalcException("Result is not a number");
        }
        return value;
    }

    public static String format(double value, int precision) {
        BigDecimal bd = new BigDecimal(value).setScale(precision, RoundingMode.HALF_UP);
        bd = bd.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : bd.stripTrailingZeros();
        return bd.toPlainString();
    }

    // expression := term (('+' | '-') term)*
    private double parseExpression() {
        double v = parseTerm();
        while (true) {
            if (accept('+')) v += parseTerm();
            else if (accept('-')) v -= parseTerm();
            else return v;
        }
    }

    // term := unary (('*' | '/' | '%') unary)*
    private double parseTerm() {
        double v = parseUnary();
        while (true) {
            if (accept('*')) {
                v *= parseUnary();
            } else if (accept('/')) {
                double d = parseUnary();
                if (d == 0) throw new CalcException("Division by zero");
                v /= d;
            } else if (accept('%')) {
                double d = parseUnary();
                if (d == 0) throw new CalcException("Division by zero");
                v %= d;
            } else {
                return v;
            }
        }
    }

    // unary := ('-' | '+') unary | power
    private double parseUnary() {
        if (accept('-')) return -parseUnary();
        if (accept('+')) return parseUnary();
        return parsePower();
    }

    // postfix := primary ('!')*   (binds tighter than '^' and unary minus)
    private double parsePostfix() {
        double v = parsePrimary();
        while (accept('!')) {
            v = factorial(v);
        }
        return v;
    }

    private static final int MAX_FACTORIAL = 20;

    private static double factorial(double x) {
        if (x < 0 || x != Math.floor(x) || x > MAX_FACTORIAL) {
            throw new CalcException("Factorial supports whole numbers 0-" + MAX_FACTORIAL);
        }
        long result = 1;
        for (int i = 2; i <= (int) x; i++) {
            result *= i;
        }
        return result;
    }

    // power := postfix ('^' unary)?   (right associative)
    private double parsePower() {
        double base = parsePostfix();
        if (accept('^')) {
            return Math.pow(base, parseUnary());
        }
        return base;
    }

    // primary := number | '(' expression ')' | name | name '(' expression ')'
    private double parsePrimary() {
        skipSpaces();
        if (pos >= src.length()) {
            throw new CalcException("Unexpected end of expression");
        }

        char c = src.charAt(pos);

        if (c == '(') {
            pos++;
            double v = parseExpression();
            if (!accept(')')) throw new CalcException("Missing ')' at position " + (pos + 1));
            return v;
        }

        if (Character.isDigit(c) || c == '.') {
            return parseNumber();
        }

        if (Character.isLetter(c)) {
            int start = pos;
            while (pos < src.length() && Character.isLetter(src.charAt(pos))) pos++;
            String name = src.substring(start, pos).toLowerCase();

            if (accept('(')) {
                double arg = parseExpression();
                if (!accept(')')) throw new CalcException("Missing ')' at position " + (pos + 1));
                return applyFunction(name, arg);
            }
            return constant(name);
        }

        throw new CalcException("Unexpected '" + c + "' at position " + (pos + 1));
    }

    private double parseNumber() {
        int start = pos;
        while (pos < src.length() && (Character.isDigit(src.charAt(pos)) || src.charAt(pos) == '.')) pos++;
        try {
            return Double.parseDouble(src.substring(start, pos));
        } catch (NumberFormatException e) {
            throw new CalcException("Invalid number '" + src.substring(start, pos) + "'");
        }
    }

    private static double constant(String name) {
        return switch (name) {
            case "pi" -> Math.PI;
            case "e" -> Math.E;
            default -> throw new CalcException("Unknown name '" + name + "'");
        };
    }

    private static double applyFunction(String name, double x) {
        return switch (name) {
            case "sqrt" -> {
                if (x < 0) throw new CalcException("sqrt of a negative number");
                yield Math.sqrt(x);
            }
            case "abs" -> Math.abs(x);
            case "sin" -> Math.sin(x);
            case "cos" -> Math.cos(x);
            case "tan" -> Math.tan(x);
            case "log" -> Math.log10(x);
            case "ln" -> Math.log(x);
            case "floor" -> Math.floor(x);
            case "ceil" -> Math.ceil(x);
            case "round" -> Math.round(x);
            case "fact" -> factorial(x);
            default -> throw new CalcException("Unknown function '" + name + "'");
        };
    }

    private boolean accept(char c) {
        skipSpaces();
        if (pos < src.length() && src.charAt(pos) == c) {
            pos++;
            return true;
        }
        return false;
    }

    private void skipSpaces() {
        while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) pos++;
    }

    public static class CalcException extends RuntimeException {
        public CalcException(String message) {
            super(message);
        }
    }
}
