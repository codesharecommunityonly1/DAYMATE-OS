package com.daymate.apps.calculator

/**
 * Small arithmetic evaluator.
 *
 * It accepts digits, operators, parentheses and decimal points only. There is
 * no expression-language interpreter, reflection or process execution.
 */
object SafeCalculator {
    fun evaluate(expression: String): Double {
        require(expression.isNotBlank()) { "expression must not be blank" }
        require(expression.length <= 200) { "expression is too long" }
        require(expression.all { it.isDigit() || it in "+-*/(). " }) {
            "expression contains unsupported characters"
        }
        val parser = Parser(expression)
        val result = parser.parseExpression()
        parser.skipSpaces()
        require(parser.atEnd()) { "unexpected trailing input" }
        require(result.isFinite()) { "result is not finite" }
        return result
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun skipSpaces() {
            while (pos < input.length && input[pos] == ' ') pos++
        }

        fun atEnd(): Boolean = pos >= input.length

        fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                skipSpaces()
                when (peek()) {
                    '+' -> { pos++; value += parseTerm() }
                    '-' -> { pos++; value -= parseTerm() }
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                skipSpaces()
                when (peek()) {
                    '*' -> { pos++; value *= parseFactor() }
                    '/' -> {
                        pos++
                        val divisor = parseFactor()
                        require(divisor != 0.0) { "division by zero" }
                        value /= divisor
                    }
                    else -> return value
                }
            }
        }

        private fun parseFactor(): Double {
            skipSpaces()
            if (peek() == '+') { pos++; return parseFactor() }
            if (peek() == '-') { pos++; return -parseFactor() }
            if (peek() == '(') {
                pos++
                val value = parseExpression()
                skipSpaces()
                require(peek() == ')') { "missing closing parenthesis" }
                pos++
                return value
            }
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
            require(pos > start) { "expected a number" }
            return input.substring(start, pos).toDouble()
        }

        private fun peek(): Char = if (pos < input.length) input[pos] else '\u0000'
    }
}
