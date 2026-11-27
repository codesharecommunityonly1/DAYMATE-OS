package com.daymate.reference.core

/** Minimal strict JSON model used only by DAYMATE configuration loading. */
sealed class JsonValue {
    data class Object(val values: Map<String, JsonValue>) : JsonValue()
    data class Array(val values: List<JsonValue>) : JsonValue()
    data class StringValue(val value: String) : JsonValue()
    data class NumberValue(val value: Long) : JsonValue()
    data class BooleanValue(val value: Boolean) : JsonValue()
    object NullValue : JsonValue()
}

class JsonParseException(message: String) : Exception(message)

/**
 * Dependency-free strict JSON reader.
 *
 * Supports objects, arrays, strings, integers, booleans and null. It rejects
 * duplicate keys, comments, trailing commas, decimals, exponents and trailing
 * characters. This is configuration parsing only, not a general JSON library.
 */
object JsonParser {
    fun parseObject(text: String): JsonValue.Object {
        val parser = Parser(text)
        val value = parser.parseValue()
        parser.skipWhitespace()
        if (!parser.atEnd()) {
            parser.fail("trailing characters after JSON value")
        }
        return value as? JsonValue.Object ?: parser.fail("root value must be an object")
    }

    private class Parser(private val text: String) {
        private var index = 0

        fun atEnd(): Boolean = index >= text.length

        fun fail(message: String): Nothing = throw JsonParseException("$message at offset $index")

        fun skipWhitespace() {
            while (index < text.length && text[index] in " \t\r\n") {
                index++
            }
        }

        fun parseValue(): JsonValue {
            skipWhitespace()
            if (atEnd()) fail("unexpected end of input")
            return when (text[index]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> JsonValue.StringValue(parseString())
                't' -> parseLiteral("true", JsonValue.BooleanValue(true))
                'f' -> parseLiteral("false", JsonValue.BooleanValue(false))
                'n' -> parseLiteral("null", JsonValue.NullValue)
                '-', in '0'..'9' -> parseNumber()
                else -> fail("unexpected character '${text[index]}'")
            }
        }

        private fun parseObject(): JsonValue.Object {
            expect('{')
            val values = LinkedHashMap<String, JsonValue>()
            skipWhitespace()
            if (!atEnd() && text[index] == '}') {
                index++
                return JsonValue.Object(values)
            }

            while (true) {
                skipWhitespace()
                if (atEnd() || text[index] != '"') fail("expected object key")
                val key = parseString()
                if (key in values) fail("duplicate object key '$key'")
                skipWhitespace()
                expect(':')
                values[key] = parseValue()
                skipWhitespace()
                if (atEnd()) fail("unterminated object")
                when (text[index]) {
                    ',' -> {
                        index++
                        continue
                    }

                    '}' -> {
                        index++
                        return JsonValue.Object(values)
                    }

                    else -> fail("expected ',' or '}'")
                }
            }
        }

        private fun parseArray(): JsonValue.Array {
            expect('[')
            val values = mutableListOf<JsonValue>()
            skipWhitespace()
            if (!atEnd() && text[index] == ']') {
                index++
                return JsonValue.Array(values)
            }

            while (true) {
                values += parseValue()
                skipWhitespace()
                if (atEnd()) fail("unterminated array")
                when (text[index]) {
                    ',' -> {
                        index++
                        continue
                    }

                    ']' -> {
                        index++
                        return JsonValue.Array(values)
                    }

                    else -> fail("expected ',' or ']'")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val result = StringBuilder()
            while (true) {
                if (atEnd()) fail("unterminated string")
                val current = text[index++]
                when {
                    current == '"' -> return result.toString()
                    current == '\\' -> result.append(parseEscape())
                    current.code < 0x20 -> fail("unescaped control character in string")
                    else -> result.append(current)
                }
            }
        }

        private fun parseEscape(): Char {
            if (atEnd()) fail("unterminated escape sequence")
            return when (text[index++]) {
                '"' -> '"'
                '\\' -> '\\'
                '/' -> '/'
                'b' -> '\b'
                'f' -> '\u000C'
                'n' -> '\n'
                'r' -> '\r'
                't' -> '\t'
                'u' -> parseUnicodeEscape()
                else -> fail("invalid escape sequence")
            }
        }

        private fun parseUnicodeEscape(): Char {
            if (index + 4 > text.length) fail("incomplete unicode escape")
            var value = 0
            repeat(4) {
                val digit = text[index++].digitToIntOrNull(16) ?: fail("invalid unicode escape")
                value = value * 16 + digit
            }
            return value.toChar()
        }

        private fun parseNumber(): JsonValue.NumberValue {
            val start = index
            if (!atEnd() && text[index] == '-') index++
            if (atEnd()) fail("incomplete number")

            if (text[index] == '0') {
                index++
                if (!atEnd() && text[index].isDigit()) fail("leading zero in number")
            } else {
                if (text[index] !in '1'..'9') fail("invalid number")
                while (!atEnd() && text[index].isDigit()) index++
            }

            if (!atEnd() && text[index] in ".eE") fail("only integer numbers are supported")
            val raw = text.substring(start, index)
            val value = raw.toLongOrNull() ?: fail("integer is out of range")
            return JsonValue.NumberValue(value)
        }

        private fun parseLiteral(literal: String, value: JsonValue): JsonValue {
            if (!text.startsWith(literal, index)) fail("invalid literal")
            index += literal.length
            return value
        }

        private fun expect(expected: Char) {
            if (atEnd() || text[index] != expected) fail("expected '$expected'")
            index++
        }
    }
}
