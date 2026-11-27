package com.daymate.core

/**
 * Strict, versioned configuration for the canonical core.
 *
 * The parser accepts only a closed set of keys, typed arrays, integers and a
 * supported schema version. A rejected candidate never replaces the active
 * snapshot. Persistence and file access belong to the platform layer.
 */

private val KNOWN_ACTION_TYPE_IDS: Set<String> = setOf(
    DaymateActionTypes.OPEN_APP,
    DaymateActionTypes.CREATE_NOTE,
    DaymateActionTypes.SET_REMINDER,
    DaymateActionTypes.MEDIA_CONTROL,
    DaymateActionTypes.ACCESSIBILITY_CHANGE,
    DaymateActionTypes.SPEAK,
    DaymateActionTypes.NAVIGATE_SETTINGS,
    DaymateActionTypes.CANCEL,
    DaymateActionTypes.SET_SYSTEM_SETTING,
)

data class CoreConfiguration(
    val schemaVersion: Int = SCHEMA_VERSION,
    val policy: CorePolicy = CorePolicy.DEFAULT,
    val receiptMaxAgeMillis: Long = DEFAULT_RECEIPT_MAX_AGE_MILLIS,
    val enabledActionTypes: Set<String> = KNOWN_ACTION_TYPE_IDS,
) {
    init {
        require(schemaVersion == SCHEMA_VERSION) { "unsupported configuration schema version" }
        require(receiptMaxAgeMillis > 0L) { "receiptMaxAgeMillis must be positive" }
        require(enabledActionTypes.isNotEmpty()) { "enabledActionTypes must not be empty" }
        require(enabledActionTypes.all { it in KNOWN_ACTION_TYPE_IDS }) { "unknown enabled action type" }
    }

    companion object {
        const val SCHEMA_VERSION: Int = 1
        val DEFAULT: CoreConfiguration = CoreConfiguration()
    }
}

enum class CoreConfigError {
    MALFORMED_JSON,
    UNKNOWN_KEY,
    WRONG_TYPE,
    UNKNOWN_ENUM_VALUE,
    DUPLICATE_VALUE,
    UNSUPPORTED_VERSION,
    INVALID_CONFIGURATION,
}

sealed class CoreConfigResult {
    data class Success(val configuration: CoreConfiguration) : CoreConfigResult()
    data class Failure(val code: CoreConfigError, val message: String) : CoreConfigResult()
}

private class ConfigException(val configCode: CoreConfigError, message: String) : Exception(message)

object CoreConfigParser {
    private val REQUESTER_TYPES = RequesterType.entries.associateBy { it.id }
    private val ACTION_CATEGORIES = ActionCategory.entries.associateBy { it.id }
    private val ACTION_RISKS = mapOf(
        "low" to ActionRisk.LOW,
        "moderate" to ActionRisk.MODERATE,
        "high" to ActionRisk.HIGH,
        "dangerous" to ActionRisk.DANGEROUS,
    )

    private val ALLOWED_KEYS = setOf(
        "schemaVersion",
        "allowedPackages",
        "allowedRequesterTypes",
        "allowedLanguageTags",
        "maxTextLength",
        "minReminderMinutes",
        "maxReminderMinutes",
        "confirmationTimeoutMillis",
        "confirmationRequiredRisks",
        "confirmationRequesterTypes",
        "dangerousCategories",
        "receiptMaxAgeMillis",
        "enabledActionTypes",
    )

    fun parse(json: String): CoreConfigResult = try {
        val root = JsonParser.parseObject(json)
        val unknown = root.values.keys - ALLOWED_KEYS
        if (unknown.isNotEmpty()) {
            throw ConfigException(
                CoreConfigError.UNKNOWN_KEY,
                "unknown configuration keys: ${unknown.sorted().joinToString(", ")}",
            )
        }

        val version = root.intValue("schemaVersion", CoreConfiguration.SCHEMA_VERSION)
        if (version != CoreConfiguration.SCHEMA_VERSION) {
            throw ConfigException(CoreConfigError.UNSUPPORTED_VERSION, "unsupported schema version $version")
        }

        val defaults = CoreConfiguration.DEFAULT
        val policy = CorePolicy(
            allowedPackages = root.stringSet("allowedPackages", defaults.policy.allowedPackages),
            allowedRequesterTypes = root.enumSet(
                "allowedRequesterTypes",
                defaults.policy.allowedRequesterTypes,
                REQUESTER_TYPES,
            ),
            allowedLanguageTags = root.stringSet("allowedLanguageTags", defaults.policy.allowedLanguageTags),
            maxTextLength = root.intValue("maxTextLength", defaults.policy.maxTextLength),
            minReminderMinutes = root.intValue("minReminderMinutes", defaults.policy.minReminderMinutes),
            maxReminderMinutes = root.intValue("maxReminderMinutes", defaults.policy.maxReminderMinutes),
            confirmationTimeoutMillis = root.longValue(
                "confirmationTimeoutMillis",
                defaults.policy.confirmationTimeoutMillis,
            ),
            confirmationRequiredRisks = root.enumSet(
                "confirmationRequiredRisks",
                defaults.policy.confirmationRequiredRisks,
                ACTION_RISKS,
            ),
            confirmationRequesterTypes = root.enumSet(
                "confirmationRequesterTypes",
                defaults.policy.confirmationRequesterTypes,
                REQUESTER_TYPES,
            ),
            dangerousCategories = root.enumSet(
                "dangerousCategories",
                defaults.policy.dangerousCategories,
                ACTION_CATEGORIES,
            ),
        )
        val configuration = CoreConfiguration(
            schemaVersion = version,
            policy = policy,
            receiptMaxAgeMillis = root.longValue("receiptMaxAgeMillis", defaults.receiptMaxAgeMillis),
            enabledActionTypes = root.stringSet("enabledActionTypes", defaults.enabledActionTypes),
        )
        CoreConfigResult.Success(configuration)
    } catch (error: JsonParseException) {
        CoreConfigResult.Failure(CoreConfigError.MALFORMED_JSON, error.message ?: "malformed JSON")
    } catch (error: ConfigException) {
        CoreConfigResult.Failure(error.configCode, error.message ?: "invalid configuration")
    } catch (error: IllegalArgumentException) {
        CoreConfigResult.Failure(CoreConfigError.INVALID_CONFIGURATION, error.message ?: "invalid configuration")
    }

    private fun JsonValue.Object.stringSet(key: String, default: Set<String>): Set<String> {
        val value = values[key] ?: return default
        if (value !is JsonValue.Array) throw ConfigException(CoreConfigError.WRONG_TYPE, "$key must be an array")
        val parsed = value.values.map { item ->
            if (item !is JsonValue.StringValue) {
                throw ConfigException(CoreConfigError.WRONG_TYPE, "$key must contain only strings")
            }
            item.value
        }
        if (parsed.size != parsed.toSet().size) {
            throw ConfigException(CoreConfigError.DUPLICATE_VALUE, "$key contains duplicate values")
        }
        return parsed.toSet()
    }

    private fun <T : Enum<T>> JsonValue.Object.enumSet(
        key: String,
        default: Set<T>,
        byId: Map<String, T>,
    ): Set<T> {
        val value = values[key] ?: return default
        if (value !is JsonValue.Array) throw ConfigException(CoreConfigError.WRONG_TYPE, "$key must be an array")
        val parsed = value.values.map { item ->
            if (item !is JsonValue.StringValue) {
                throw ConfigException(CoreConfigError.WRONG_TYPE, "$key must contain only strings")
            }
            byId[item.value] ?: throw ConfigException(
                CoreConfigError.UNKNOWN_ENUM_VALUE,
                "unknown value '${item.value}' in $key",
            )
        }
        if (parsed.size != parsed.toSet().size) {
            throw ConfigException(CoreConfigError.DUPLICATE_VALUE, "$key contains duplicate values")
        }
        return parsed.toSet()
    }

    private fun JsonValue.Object.intValue(key: String, default: Int): Int {
        val value = values[key] ?: return default
        if (value !is JsonValue.NumberValue) throw ConfigException(CoreConfigError.WRONG_TYPE, "$key must be an integer")
        if (value.value !in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) {
            throw ConfigException(CoreConfigError.INVALID_CONFIGURATION, "$key is outside the integer range")
        }
        return value.value.toInt()
    }

    private fun JsonValue.Object.longValue(key: String, default: Long): Long {
        val value = values[key] ?: return default
        if (value !is JsonValue.NumberValue) throw ConfigException(CoreConfigError.WRONG_TYPE, "$key must be an integer")
        return value.value
    }
}

/** Holds one immutable active snapshot and replaces it only after validation succeeds. */
class CoreConfigurationStore(initial: CoreConfiguration = CoreConfiguration.DEFAULT) {
    private val lock = Any()
    @Volatile
    private var active: CoreConfiguration = initial
    private val successfulSnapshots = mutableListOf(initial)

    fun snapshot(): CoreConfiguration = active

    fun replace(candidate: CoreConfiguration): CoreConfigResult = synchronized(lock) {
        val result = try {
            require(candidate.schemaVersion == CoreConfiguration.SCHEMA_VERSION)
            CoreConfigResult.Success(candidate)
        } catch (error: IllegalArgumentException) {
            CoreConfigResult.Failure(
                CoreConfigError.INVALID_CONFIGURATION,
                error.message ?: "invalid configuration",
            )
        }
        if (result is CoreConfigResult.Success) {
            active = candidate
            successfulSnapshots += candidate
        }
        result
    }

    fun replace(json: String): CoreConfigResult {
        val parsed = CoreConfigParser.parse(json)
        return if (parsed is CoreConfigResult.Success) replace(parsed.configuration) else parsed
    }

    fun successfulSnapshots(): List<CoreConfiguration> = synchronized(lock) { successfulSnapshots.toList() }
}
