package com.daymate.reference.core

enum class PolicyConfigError {
    MALFORMED_JSON,
    UNKNOWN_KEY,
    WRONG_TYPE,
    UNKNOWN_ENUM_VALUE,
    DUPLICATE_VALUE,
    INVALID_POLICY,
}

sealed class PolicyConfigResult {
    data class Success(val policy: DaymatePolicy) : PolicyConfigResult()
    data class Failure(val code: PolicyConfigError, val message: String) : PolicyConfigResult()
}

private class ConfigException(val configCode: PolicyConfigError, message: String) : Exception(message)

/** Strict loader for DAYMATE policy JSON. Unknown keys are rejected, not ignored. */
object DaymatePolicyConfig {
    private val REQUESTER_TYPES = RequesterType.entries.associateBy { it.id }
    private val ACTION_CATEGORIES = ActionCategory.entries.associateBy { it.id }

    private val ALLOWED_KEYS = setOf(
        "allowedPackages",
        "allowedRequesterTypes",
        "allowedLanguageTags",
        "maxTextLength",
        "minReminderMinutes",
        "maxReminderMinutes",
        "confirmationTimeoutMillis",
        "confirmationRequiredCategories",
        "confirmationRequesterTypes",
    )

    fun parse(json: String): PolicyConfigResult = try {
        val root = JsonParser.parseObject(json)
        val unknownKeys = root.values.keys - ALLOWED_KEYS
        if (unknownKeys.isNotEmpty()) {
            throw ConfigException(
                PolicyConfigError.UNKNOWN_KEY,
                "unknown policy keys: ${unknownKeys.sorted().joinToString(", ")}",
            )
        }

        val default = DaymatePolicy.DEFAULT
        val policy = DaymatePolicy(
            allowedPackages = root.stringSet("allowedPackages", default.allowedPackages),
            allowedRequesterTypes = root.enumSet(
                "allowedRequesterTypes",
                default.allowedRequesterTypes,
                REQUESTER_TYPES,
            ),
            allowedLanguageTags = root.stringSet("allowedLanguageTags", default.allowedLanguageTags),
            maxTextLength = root.intValue("maxTextLength", default.maxTextLength),
            minReminderMinutes = root.intValue("minReminderMinutes", default.minReminderMinutes),
            maxReminderMinutes = root.intValue("maxReminderMinutes", default.maxReminderMinutes),
            confirmationTimeoutMillis = root.longValue(
                "confirmationTimeoutMillis",
                default.confirmationTimeoutMillis,
            ),
            confirmationRequiredCategories = root.enumSet(
                "confirmationRequiredCategories",
                default.confirmationRequiredCategories,
                ACTION_CATEGORIES,
            ),
            confirmationRequesterTypes = root.enumSet(
                "confirmationRequesterTypes",
                default.confirmationRequesterTypes,
                REQUESTER_TYPES,
            ),
        )
        PolicyConfigResult.Success(policy)
    } catch (error: JsonParseException) {
        PolicyConfigResult.Failure(PolicyConfigError.MALFORMED_JSON, error.message ?: "malformed JSON")
    } catch (error: ConfigException) {
        PolicyConfigResult.Failure(error.configCode, error.message ?: "invalid configuration")
    } catch (error: IllegalArgumentException) {
        PolicyConfigResult.Failure(PolicyConfigError.INVALID_POLICY, error.message ?: "invalid policy")
    }

    private fun JsonValue.Object.stringSet(key: String, default: Set<String>): Set<String> {
        val value = values[key] ?: return default
        if (value !is JsonValue.Array) {
            throw ConfigException(PolicyConfigError.WRONG_TYPE, "$key must be an array of strings")
        }
        val parsed = value.values.map { item ->
            if (item !is JsonValue.StringValue) {
                throw ConfigException(PolicyConfigError.WRONG_TYPE, "$key must contain only strings")
            }
            item.value
        }
        if (parsed.size != parsed.toSet().size) {
            throw ConfigException(PolicyConfigError.DUPLICATE_VALUE, "$key contains duplicate values")
        }
        return parsed.toSet()
    }

    private inline fun <reified T : Enum<T>> JsonValue.Object.enumSet(
        key: String,
        default: Set<T>,
        byId: Map<String, T>,
    ): Set<T> {
        val value = values[key] ?: return default
        if (value !is JsonValue.Array) {
            throw ConfigException(PolicyConfigError.WRONG_TYPE, "$key must be an array of strings")
        }
        val parsed = value.values.map { item ->
            if (item !is JsonValue.StringValue) {
                throw ConfigException(PolicyConfigError.WRONG_TYPE, "$key must contain only strings")
            }
            byId[item.value] ?: throw ConfigException(
                PolicyConfigError.UNKNOWN_ENUM_VALUE,
                "unknown ${T::class.java.simpleName} value '${item.value}' in $key",
            )
        }
        if (parsed.size != parsed.toSet().size) {
            throw ConfigException(PolicyConfigError.DUPLICATE_VALUE, "$key contains duplicate values")
        }
        return parsed.toSet()
    }

    private fun JsonValue.Object.intValue(key: String, default: Int): Int {
        val value = values[key] ?: return default
        if (value !is JsonValue.NumberValue) {
            throw ConfigException(PolicyConfigError.WRONG_TYPE, "$key must be an integer")
        }
        if (value.value !in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) {
            throw ConfigException(PolicyConfigError.INVALID_POLICY, "$key is out of integer range")
        }
        return value.value.toInt()
    }

    private fun JsonValue.Object.longValue(key: String, default: Long): Long {
        val value = values[key] ?: return default
        if (value !is JsonValue.NumberValue) {
            throw ConfigException(PolicyConfigError.WRONG_TYPE, "$key must be an integer")
        }
        return value.value
    }
}
