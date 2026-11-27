//! Dependency-free JSON configuration for DAYMATE policy rules.
//!
//! A small strict parser is used intentionally: Phase 1 must remain
//! reproducible on the available host without downloading crates. The parser
//! supports the JSON subset needed by policy configuration and rejects
//! trailing data, duplicate keys, leading zeros and non-integer numbers.

use std::collections::{BTreeMap, BTreeSet};

use crate::action::Requester;
use crate::error::{CoreError, Result};
use crate::policy::{PolicyEngine, PolicyRule};

const MIN_TIMEOUT_MS: i64 = 100;
const MAX_TIMEOUT_MS: i64 = 60_000;

#[derive(Debug, Clone, PartialEq)]
enum JsonValue {
    Null,
    Bool(bool),
    Number(i64),
    String(String),
    Array(Vec<JsonValue>),
    Object(BTreeMap<String, JsonValue>),
}

struct Parser<'a> {
    bytes: &'a [u8],
    pos: usize,
}

impl<'a> Parser<'a> {
    fn new(text: &'a str) -> Self {
        Self {
            bytes: text.as_bytes(),
            pos: 0,
        }
    }

    fn parse(mut self) -> Result<JsonValue> {
        self.skip_whitespace();
        let value = self.parse_value()?;
        self.skip_whitespace();
        if self.pos != self.bytes.len() {
            return Err(self.error("trailing characters after JSON value"));
        }
        Ok(value)
    }

    fn error(&self, message: &str) -> CoreError {
        CoreError::InvalidPolicy(format!("{} at byte {}", message, self.pos))
    }

    fn peek(&self) -> Option<u8> {
        self.bytes.get(self.pos).copied()
    }

    fn skip_whitespace(&mut self) {
        while matches!(self.peek(), Some(b' ' | b'\n' | b'\r' | b'\t')) {
            self.pos += 1;
        }
    }

    fn expect_byte(&mut self, expected: u8) -> Result<()> {
        if self.peek() == Some(expected) {
            self.pos += 1;
            Ok(())
        } else {
            let message = format!("expected '{}'", expected as char);
            Err(self.error(&message))
        }
    }

    fn expect_literal(&mut self, literal: &str) -> Result<()> {
        for expected in literal.bytes() {
            if self.peek() != Some(expected) {
                return Err(self.error(&format!("expected '{}'", literal)));
            }
            self.pos += 1;
        }
        Ok(())
    }

    fn parse_value(&mut self) -> Result<JsonValue> {
        self.skip_whitespace();
        match self.peek() {
            Some(b'{') => self.parse_object(),
            Some(b'[') => self.parse_array(),
            Some(b'"') => Ok(JsonValue::String(self.parse_string()?)),
            Some(b't') => {
                self.expect_literal("true")?;
                Ok(JsonValue::Bool(true))
            }
            Some(b'f') => {
                self.expect_literal("false")?;
                Ok(JsonValue::Bool(false))
            }
            Some(b'n') => {
                self.expect_literal("null")?;
                Ok(JsonValue::Null)
            }
            Some(b'-' | b'0'..=b'9') => self.parse_number(),
            Some(_) => Err(self.error("unexpected character")),
            None => Err(self.error("unexpected end of input")),
        }
    }

    fn parse_number(&mut self) -> Result<JsonValue> {
        let start = self.pos;
        if self.peek() == Some(b'-') {
            self.pos += 1;
        }
        match self.peek() {
            Some(b'0') => {
                self.pos += 1;
                if matches!(self.peek(), Some(b'0'..=b'9')) {
                    return Err(self.error("leading zero in number"));
                }
            }
            Some(b'1'..=b'9') => {
                while matches!(self.peek(), Some(b'0'..=b'9')) {
                    self.pos += 1;
                }
            }
            _ => return Err(self.error("invalid number")),
        }
        if matches!(self.peek(), Some(b'.' | b'e' | b'E')) {
            return Err(self.error("only integer numbers are supported"));
        }
        let text = std::str::from_utf8(&self.bytes[start..self.pos])
            .map_err(|_| self.error("invalid number encoding"))?;
        let value = text
            .parse::<i64>()
            .map_err(|_| self.error("number is outside the supported range"))?;
        Ok(JsonValue::Number(value))
    }

    fn parse_string(&mut self) -> Result<String> {
        self.expect_byte(b'"')?;
        let mut output: Vec<u8> = Vec::new();
        loop {
            let byte = match self.peek() {
                Some(byte) => byte,
                None => return Err(self.error("unterminated string")),
            };
            self.pos += 1;
            match byte {
                b'"' => break,
                b'\\' => {
                    let escape = match self.peek() {
                        Some(escape) => escape,
                        None => return Err(self.error("unterminated escape sequence")),
                    };
                    self.pos += 1;
                    match escape {
                        b'"' => output.push(b'"'),
                        b'\\' => output.push(b'\\'),
                        b'/' => output.push(b'/'),
                        b'b' => output.push(0x08),
                        b'f' => output.push(0x0c),
                        b'n' => output.push(b'\n'),
                        b'r' => output.push(b'\r'),
                        b't' => output.push(b'\t'),
                        b'u' => {
                            let first = self.parse_hex4()?;
                            let codepoint = if (0xd800..=0xdbff).contains(&first) {
                                if self.peek() != Some(b'\\')
                                    || self.bytes.get(self.pos + 1) != Some(&b'u')
                                {
                                    return Err(self.error("missing low surrogate"));
                                }
                                self.pos += 2;
                                let second = self.parse_hex4()?;
                                if !(0xdc00..=0xdfff).contains(&second) {
                                    return Err(self.error("invalid low surrogate"));
                                }
                                0x1_0000 + ((first - 0xd800) << 10) + (second - 0xdc00)
                            } else if (0xdc00..=0xdfff).contains(&first) {
                                return Err(self.error("unexpected low surrogate"));
                            } else {
                                first
                            };
                            let character = char::from_u32(codepoint)
                                .ok_or_else(|| self.error("invalid Unicode code point"))?;
                            let mut buffer = [0u8; 4];
                            output.extend_from_slice(character.encode_utf8(&mut buffer).as_bytes());
                        }
                        _ => return Err(self.error("invalid escape sequence")),
                    }
                }
                0x00..=0x1f => return Err(self.error("control character in string")),
                _ => output.push(byte),
            }
        }
        String::from_utf8(output).map_err(|_| self.error("invalid UTF-8 in string"))
    }

    fn parse_hex4(&mut self) -> Result<u32> {
        let mut value = 0u32;
        for _ in 0..4 {
            let byte = match self.peek() {
                Some(byte) => byte,
                None => return Err(self.error("incomplete Unicode escape")),
            };
            self.pos += 1;
            let digit = match byte {
                b'0'..=b'9' => u32::from(byte - b'0'),
                b'a'..=b'f' => u32::from(byte - b'a') + 10,
                b'A'..=b'F' => u32::from(byte - b'A') + 10,
                _ => return Err(self.error("invalid hexadecimal digit")),
            };
            value = value * 16 + digit;
        }
        Ok(value)
    }

    fn parse_object(&mut self) -> Result<JsonValue> {
        self.expect_byte(b'{')?;
        let mut object = BTreeMap::new();
        self.skip_whitespace();
        if self.peek() == Some(b'}') {
            self.pos += 1;
            return Ok(JsonValue::Object(object));
        }
        loop {
            self.skip_whitespace();
            if self.peek() != Some(b'"') {
                return Err(self.error("expected object key"));
            }
            let key = self.parse_string()?;
            self.skip_whitespace();
            self.expect_byte(b':')?;
            let value = self.parse_value()?;
            if object.insert(key, value).is_some() {
                return Err(self.error("duplicate object key"));
            }
            self.skip_whitespace();
            match self.peek() {
                Some(b',') => self.pos += 1,
                Some(b'}') => {
                    self.pos += 1;
                    break;
                }
                _ => return Err(self.error("expected ',' or '}'")),
            }
        }
        Ok(JsonValue::Object(object))
    }

    fn parse_array(&mut self) -> Result<JsonValue> {
        self.expect_byte(b'[')?;
        let mut array = Vec::new();
        self.skip_whitespace();
        if self.peek() == Some(b']') {
            self.pos += 1;
            return Ok(JsonValue::Array(array));
        }
        loop {
            array.push(self.parse_value()?);
            self.skip_whitespace();
            match self.peek() {
                Some(b',') => self.pos += 1,
                Some(b']') => {
                    self.pos += 1;
                    break;
                }
                _ => return Err(self.error("expected ',' or ']'")),
            }
        }
        Ok(JsonValue::Array(array))
    }
}

fn field<'a>(object: &'a BTreeMap<String, JsonValue>, name: &str) -> Result<&'a JsonValue> {
    object
        .get(name)
        .ok_or_else(|| CoreError::InvalidPolicy(format!("missing required field '{name}'")))
}

fn expect_object<'a>(value: &'a JsonValue, name: &str) -> Result<&'a BTreeMap<String, JsonValue>> {
    match value {
        JsonValue::Object(object) => Ok(object),
        _ => Err(CoreError::InvalidPolicy(format!(
            "'{name}' must be an object"
        ))),
    }
}

fn expect_array<'a>(value: &'a JsonValue, name: &str) -> Result<&'a Vec<JsonValue>> {
    match value {
        JsonValue::Array(array) => Ok(array),
        _ => Err(CoreError::InvalidPolicy(format!(
            "'{name}' must be an array"
        ))),
    }
}

fn expect_string<'a>(value: &'a JsonValue, name: &str) -> Result<&'a str> {
    match value {
        JsonValue::String(text) => Ok(text),
        _ => Err(CoreError::InvalidPolicy(format!(
            "'{name}' must be a string"
        ))),
    }
}

fn expect_bool(value: &JsonValue, name: &str) -> Result<bool> {
    match value {
        JsonValue::Bool(value) => Ok(*value),
        _ => Err(CoreError::InvalidPolicy(format!(
            "'{name}' must be a boolean"
        ))),
    }
}

fn expect_i64(value: &JsonValue, name: &str) -> Result<i64> {
    match value {
        JsonValue::Number(number) => Ok(*number),
        _ => Err(CoreError::InvalidPolicy(format!(
            "'{name}' must be an integer"
        ))),
    }
}

/// Parsed and validated policy configuration.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PolicyConfig {
    pub rules: Vec<PolicyRule>,
}

impl PolicyConfig {
    pub fn from_json(text: &str) -> Result<Self> {
        let root = Parser::new(text).parse()?;
        let root = expect_object(&root, "root")?;
        let rules_value = expect_array(field(root, "rules")?, "rules")?;

        let mut rules = Vec::with_capacity(rules_value.len());
        let mut seen = BTreeSet::new();
        for (index, item) in rules_value.iter().enumerate() {
            let rule_object = expect_object(item, &format!("rules[{index}]"))?;

            let action_id = expect_string(field(rule_object, "action_id")?, "action_id")?;
            if action_id.is_empty() || action_id.chars().any(char::is_control) {
                return Err(CoreError::InvalidPolicy(format!(
                    "rules[{index}].action_id must be a non-empty identifier"
                )));
            }
            if !seen.insert(action_id.to_string()) {
                return Err(CoreError::InvalidPolicy(format!(
                    "duplicate action_id '{action_id}'"
                )));
            }

            let allowed = expect_bool(field(rule_object, "allowed")?, "allowed")?;

            let requesters_value = expect_array(field(rule_object, "requesters")?, "requesters")?;
            let mut requesters = Vec::with_capacity(requesters_value.len());
            for (requester_index, entry) in requesters_value.iter().enumerate() {
                let name = expect_string(entry, &format!("requesters[{requester_index}]"))?;
                let requester = Requester::parse(name).ok_or_else(|| {
                    CoreError::InvalidPolicy(format!("unknown requester '{name}'"))
                })?;
                if !requesters.contains(&requester) {
                    requesters.push(requester);
                }
            }

            let requires_confirmation = expect_bool(
                field(rule_object, "requires_confirmation")?,
                "requires_confirmation",
            )?;
            let timeout_ms = expect_i64(field(rule_object, "timeout_ms")?, "timeout_ms")?;
            if !(MIN_TIMEOUT_MS..=MAX_TIMEOUT_MS).contains(&timeout_ms) {
                return Err(CoreError::InvalidPolicy(format!(
                    "rules[{index}].timeout_ms must be between 100 and 60000"
                )));
            }

            let rule = PolicyRule {
                action_id: action_id.to_string(),
                allowed,
                allowed_requesters: requesters,
                requires_confirmation,
                timeout_ms: timeout_ms as u32,
            };
            rule.validate()?;
            rules.push(rule);
        }

        if rules.is_empty() {
            return Err(CoreError::InvalidPolicy(
                "policy must contain at least one rule".to_string(),
            ));
        }
        Ok(Self { rules })
    }

    pub fn into_engine(self) -> Result<PolicyEngine> {
        PolicyEngine::new(self.rules)
    }
}

/// Built-in configuration equivalent to [`PolicyEngine::builtin`].
pub fn default_policy_json() -> &'static str {
    r#"{
  "rules": [
    {
      "action_id": "open_app",
      "allowed": true,
      "requesters": ["voice", "accessibility"],
      "requires_confirmation": false,
      "timeout_ms": 3000
    },
    {
      "action_id": "set_volume",
      "allowed": true,
      "requesters": ["voice", "accessibility", "system"],
      "requires_confirmation": false,
      "timeout_ms": 2000
    },
    {
      "action_id": "toggle_wifi",
      "allowed": true,
      "requesters": ["voice", "system"],
      "requires_confirmation": true,
      "timeout_ms": 8000
    },
    {
      "action_id": "create_note",
      "allowed": true,
      "requesters": ["voice", "accessibility"],
      "requires_confirmation": false,
      "timeout_ms": 3000
    },
    {
      "action_id": "set_reminder",
      "allowed": true,
      "requesters": ["voice", "accessibility"],
      "requires_confirmation": false,
      "timeout_ms": 3000
    },
    {
      "action_id": "speak",
      "allowed": true,
      "requesters": ["voice", "accessibility", "system"],
      "requires_confirmation": false,
      "timeout_ms": 5000
    }
  ]
}"#
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_escaped_unicode_and_surrogate_pairs() {
        let json = r#"{"label":"\u0939\u094d\u092f\u093e","emoji":"\ud83d\ude00"}"#;
        let value = Parser::new(json).parse().unwrap();
        let object = expect_object(&value, "root").unwrap();
        assert_eq!(
            expect_string(field(object, "label").unwrap(), "label").unwrap(),
            "ह्या"
        );
        assert_eq!(
            expect_string(field(object, "emoji").unwrap(), "emoji").unwrap(),
            "😀"
        );
    }

    #[test]
    fn rejects_leading_zero_and_trailing_data() {
        assert!(Parser::new(r#"{"n":01}"#).parse().is_err());
        assert!(Parser::new(r#"{"n":1} trailing"#).parse().is_err());
    }

    #[test]
    fn rejects_duplicate_object_keys() {
        assert!(Parser::new(r#"{"a":1,"a":2}"#).parse().is_err());
    }

    #[test]
    fn default_configuration_is_valid() {
        let config = PolicyConfig::from_json(default_policy_json()).unwrap();
        assert_eq!(config.rules.len(), 6);
        let engine = config.into_engine().unwrap();
        assert_eq!(engine.action_ids().len(), 6);
        assert!(engine.rule("toggle_wifi").unwrap().requires_confirmation);
    }

    #[test]
    fn malformed_policy_is_rejected() {
        assert!(matches!(
            PolicyConfig::from_json(r#"{"rules":["#),
            Err(CoreError::InvalidPolicy(_))
        ));
        assert!(matches!(
            PolicyConfig::from_json(r#"{"rules":[]}"#),
            Err(CoreError::InvalidPolicy(_))
        ));
    }
}
