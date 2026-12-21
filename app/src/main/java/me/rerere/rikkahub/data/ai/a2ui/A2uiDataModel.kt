package me.rerere.rikkahub.data.ai.a2ui

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

/**
 * Scope passed when rendering dynamic A2UI list templates (`template: { dataBinding, componentId }`).
 */
data class A2uiBindScope(
    val itemBasePath: String? = null,
    val itemIndex: Int? = null,
)

/**
 * Pure Kotlin A2UI v1.0 data model engine:
 * - RFC 6901 JSON Pointer read/write (`/a/b/0`)
 * - Two-way immutable updates for interactive controls
 * - Bound value resolution (v0.9 `literalString`/`path` and v1.0 `{ "path": "/..." }` + `${/path}` interpolation)
 * - Standard A2UI v1.0 client-side functions (`formatString`, `formatNumber`, `formatCurrency`,
 *   `pluralize`, `required`, `regex`, `length`, `numeric`, `email`, `and`, `or`, `not`, comparisons)
 */
object A2uiDataModel {

    private val interpolationRegex = Regex("""\$\{([^}]+)\}""")
    private val emailRegex = Regex("""^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")

    fun getAtPointer(root: JsonElement, pointer: String?, scope: A2uiBindScope = A2uiBindScope()): JsonElement? {
        if (pointer.isNullOrBlank()) return null
        val trimmed = pointer.trim()
        if (trimmed == "@index") {
            return scope.itemIndex?.let { JsonPrimitive(it) }
        }
        val effectivePointer = resolveEffectivePointer(trimmed, scope)
        if (effectivePointer == "/" || effectivePointer.isEmpty()) return root

        val tokens = splitPointer(effectivePointer)
        var current: JsonElement = root
        for (token in tokens) {
            current = when (current) {
                is JsonObject -> current[token] ?: return null
                is JsonArray -> {
                    val idx = token.toIntOrNull() ?: return null
                    if (idx !in current.indices) return null
                    current[idx]
                }
                else -> return null
            }
        }
        return current
    }

    fun setAtPointer(
        root: JsonObject,
        pointer: String,
        value: JsonElement,
        scope: A2uiBindScope = A2uiBindScope(),
    ): JsonObject {
        val effectivePointer = resolveEffectivePointer(pointer.trim(), scope)
        val tokens = splitPointer(effectivePointer)
        if (tokens.isEmpty()) {
            return (value as? JsonObject) ?: root
        }
        val updated = setRecursive(root, tokens, 0, value)
        return (updated as? JsonObject) ?: root
    }

    fun mergeDataModel(base: JsonObject, patch: JsonObject): JsonObject {
        if (patch.isEmpty()) return base
        val merged = base.toMutableMap()
        patch.forEach { (key, value) ->
            val existing = merged[key]
            merged[key] = if (existing is JsonObject && value is JsonObject) {
                mergeDataModel(existing, value)
            } else {
                value
            }
        }
        return JsonObject(merged)
    }

    fun appendToArrayAtPointer(
        root: JsonObject,
        pointer: String,
        item: JsonElement,
        scope: A2uiBindScope = A2uiBindScope(),
    ): JsonObject {
        val current = getAtPointer(root, pointer, scope) as? JsonArray ?: JsonArray(emptyList())
        return setAtPointer(root, pointer, JsonArray(current + item), scope)
    }

    fun removeFromArrayAtPointer(
        root: JsonObject,
        pointer: String,
        index: Int,
        scope: A2uiBindScope = A2uiBindScope(),
    ): JsonObject {
        val current = getAtPointer(root, pointer, scope) as? JsonArray ?: return root
        if (index !in current.indices) return root
        val next = current.toMutableList().apply { removeAt(index) }
        return setAtPointer(root, pointer, JsonArray(next), scope)
    }

    fun extractBindingPath(element: JsonElement?, scope: A2uiBindScope = A2uiBindScope()): String? {
        val obj = element as? JsonObject ?: return null
        val rawPath = obj.stringOrNull("path") ?: obj.stringOrNull("bind") ?: return null
        return resolveEffectivePointer(rawPath.trim(), scope)
    }

    fun resolveElement(
        element: JsonElement?,
        dataModel: JsonObject,
        scope: A2uiBindScope = A2uiBindScope(),
    ): JsonElement? {
        if (element == null || element is JsonNull) return null
        return when (element) {
            is JsonPrimitive -> {
                if (element.isString) {
                    val content = element.contentOrNull.orEmpty()
                    if (content.contains("\${")) {
                        JsonPrimitive(interpolateString(content, dataModel, scope))
                    } else if (content == "@index" && scope.itemIndex != null) {
                        JsonPrimitive(scope.itemIndex)
                    } else {
                        element
                    }
                } else {
                    element
                }
            }
            is JsonObject -> {
                // 1. A2UI v1.0 function call object: { "call": "formatCurrency", "args": { ... } }
                val callName = element.stringOrNull("call") ?: element.stringOrNull("fn")
                if (!callName.isNullOrBlank()) {
                    return evaluateFunction(callName, element["args"], dataModel, scope)
                }

                // 2. JSON Pointer binding: { "path": "/user/name" } (optional literal fallback)
                val path = element.stringOrNull("path") ?: element.stringOrNull("bind")
                if (!path.isNullOrBlank()) {
                    val bound = getAtPointer(dataModel, path, scope)
                    if (bound != null && bound !is JsonNull) return bound
                }

                // 3. A2UI v0.9 literal wrappers
                if (element.containsKey("literalString")) {
                    val lit = element.stringOrNull("literalString").orEmpty()
                    return JsonPrimitive(interpolateString(lit, dataModel, scope))
                }
                if (element.containsKey("literalNumber")) return element["literalNumber"]
                if (element.containsKey("literalBoolean")) return element["literalBoolean"]
                if (element.containsKey("literalArray")) return element["literalArray"]
                if (element.containsKey("default")) return resolveElement(element["default"], dataModel, scope)

                element
            }
            is JsonArray -> element
        }
    }

    fun resolveString(
        element: JsonElement?,
        dataModel: JsonObject,
        scope: A2uiBindScope = A2uiBindScope(),
        fallback: String = "",
    ): String {
        val resolved = resolveElement(element, dataModel, scope) ?: return fallback
        return when (resolved) {
            is JsonPrimitive -> {
                val raw = resolved.contentOrNull ?: fallback
                if (raw.contains("\${")) interpolateString(raw, dataModel, scope) else raw
            }
            else -> fallback
        }
    }

    fun resolveDouble(
        element: JsonElement?,
        dataModel: JsonObject,
        scope: A2uiBindScope = A2uiBindScope(),
    ): Double? {
        val resolved = resolveElement(element, dataModel, scope) ?: return null
        val prim = resolved as? JsonPrimitive ?: return null
        return prim.doubleOrNull ?: prim.contentOrNull?.toDoubleOrNull()
    }

    fun resolveInt(
        element: JsonElement?,
        dataModel: JsonObject,
        scope: A2uiBindScope = A2uiBindScope(),
    ): Int? {
        return resolveDouble(element, dataModel, scope)?.toInt()
    }

    fun resolveBoolean(
        element: JsonElement?,
        dataModel: JsonObject,
        scope: A2uiBindScope = A2uiBindScope(),
        fallback: Boolean = false,
    ): Boolean {
        val resolved = resolveElement(element, dataModel, scope) ?: return fallback
        val prim = resolved as? JsonPrimitive ?: return fallback
        prim.booleanOrNull?.let { return it }
        prim.doubleOrNull?.let { return it != 0.0 }
        return when (prim.contentOrNull?.trim()?.lowercase()) {
            "true", "1", "yes" -> true
            "false", "0", "no", "" -> false
            else -> fallback
        }
    }

    fun resolveStringList(
        element: JsonElement?,
        dataModel: JsonObject,
        scope: A2uiBindScope = A2uiBindScope(),
    ): List<String> {
        val resolved = resolveElement(element, dataModel, scope) ?: return emptyList()
        return when (resolved) {
            is JsonArray -> resolved.mapNotNull { item ->
                resolveString(item, dataModel, scope).takeIf { it.isNotBlank() }
            }
            is JsonPrimitive -> resolved.contentOrNull?.takeIf { it.isNotBlank() }?.let { listOf(it) } ?: emptyList()
            else -> emptyList()
        }
    }

    fun isVisible(
        visibleIf: JsonElement?,
        dataModel: JsonObject,
        scope: A2uiBindScope = A2uiBindScope(),
    ): Boolean {
        if (visibleIf == null || visibleIf is JsonNull) return true
        return resolveBoolean(visibleIf, dataModel, scope, fallback = true)
    }

    fun evaluateValidationChecks(
        checks: JsonElement?,
        value: JsonElement?,
        dataModel: JsonObject,
        scope: A2uiBindScope = A2uiBindScope(),
    ): String? {
        val list = checks as? JsonArray ?: return null
        for (entry in list) {
            val checkObj = entry as? JsonObject ?: continue
            val message = checkObj.stringOrNull("message") ?: "Invalid value"
            val condition = checkObj["condition"]
            val valid = if (condition != null) {
                resolveBoolean(condition, dataModel, scope, fallback = true)
            } else {
                val fn = checkObj.stringOrNull("call") ?: checkObj.stringOrNull("rule")
                if (!fn.isNullOrBlank()) {
                    val args = (checkObj["args"] as? JsonObject)?.let { existing ->
                        if (existing.containsKey("value")) existing
                        else JsonObject(existing + ("value" to (value ?: JsonNull)))
                    } ?: JsonObject(mapOf("value" to (value ?: JsonNull)))
                    val res = evaluateFunction(fn, args, dataModel, scope)
                    (res as? JsonPrimitive)?.booleanOrNull ?: true
                } else {
                    true
                }
            }
            if (!valid) return message
        }
        return null
    }

    fun interpolateString(
        template: String,
        dataModel: JsonObject,
        scope: A2uiBindScope = A2uiBindScope(),
    ): String {
        if (!template.contains("\${")) return template
        return interpolationRegex.replace(template) { match ->
            val expr = match.groupValues[1].trim()
            val value = getAtPointer(dataModel, expr, scope)
            when (value) {
                is JsonPrimitive -> value.contentOrNull.orEmpty()
                is JsonArray, is JsonObject -> formatContextValue(value)
                else -> ""
            }
        }
    }

    private val checklistKnownKeys = setOf(
        "id",
        "label",
        "title",
        "subtitle",
        "description",
        "checked",
        "amount",
        "price",
        "badge",
    )

    /**
     * Formats any resolved JSON value from an A2UI `dataModel` into clean, lossless text for
     * `send_message` context payloads and string interpolation:
     * - Primitives -> plain string
     * - Primitive arrays -> comma-separated list
     * - Checklist-style object arrays (`label`/`title` + `checked`) -> readable `- [x] Label (amount)` lines
     * - Arbitrary objects / object arrays -> compact JSON so structured data is never dropped
     */
    fun formatContextValue(element: JsonElement?): String {
        return when (element) {
            null, is JsonNull -> ""
            is JsonPrimitive -> element.contentOrNull.orEmpty()
            is JsonArray -> {
                if (element.isEmpty()) return "[]"
                if (element.all { it is JsonPrimitive }) {
                    element.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                } else {
                    val objects = element.mapNotNull { it as? JsonObject }
                    val isChecklistArray = objects.size == element.size && objects.all { obj ->
                        val hasLabel = obj.stringOrNull("label") != null || obj.stringOrNull("title") != null
                        val hasChecked = obj.booleanOrNull("checked") != null
                        val onlyKnownKeys = obj.keys.all { it in checklistKnownKeys }
                        hasLabel && hasChecked && onlyKnownKeys
                    }
                    if (isChecklistArray) {
                        objects.joinToString("\n") { obj ->
                            val mark = if (obj.booleanOrNull("checked") == true) "[x]" else "[ ]"
                            val label = obj.stringOrNull("label") ?: obj.stringOrNull("title").orEmpty()
                            val amount = obj.doubleOrNull("amount") ?: obj.doubleOrNull("price")
                            val amountStr = amount?.let { num ->
                                if (num % 1.0 == 0.0) " (${num.toLong()})" else " ($num)"
                            }.orEmpty()
                            "- $mark $label$amountStr"
                        }
                    } else {
                        element.toString()
                    }
                }
            }
            is JsonObject -> element.toString()
        }
    }

    fun resolveActionContext(
        rawContext: JsonElement?,
        dataModel: JsonObject,
        scope: A2uiBindScope = A2uiBindScope(),
    ): Map<String, String> {
        val result = linkedMapOf<String, String>()
        when (rawContext) {
            is JsonObject -> {
                rawContext.forEach { (k, v) ->
                    val resolved = resolveElement(v, dataModel, scope)
                    val formatted = formatContextValue(resolved)
                    if (formatted.isNotBlank()) result[k] = formatted
                }
            }
            is JsonArray -> {
                rawContext.forEach { item ->
                    val obj = item as? JsonObject ?: return@forEach
                    val k = obj.stringOrNull("key") ?: return@forEach
                    val resolved = resolveElement(obj["value"], dataModel, scope)
                    val formatted = formatContextValue(resolved)
                    if (formatted.isNotBlank()) result[k] = formatted
                }
            }
            else -> Unit
        }
        return result
    }

    private fun evaluateFunction(
        name: String,
        rawArgs: JsonElement?,
        dataModel: JsonObject,
        scope: A2uiBindScope,
    ): JsonElement {
        val argsObj = rawArgs as? JsonObject
        val argsArr = rawArgs as? JsonArray

        fun arg(key: String, index: Int = 0): JsonElement? =
            argsObj?.get(key) ?: argsArr?.getOrNull(index)

        return when (name.trim().lowercase()) {
            "formatstring" -> {
                val raw = resolveString(arg("value", 0) ?: arg("template", 0), dataModel, scope)
                JsonPrimitive(interpolateString(raw, dataModel, scope))
            }
            "formatnumber" -> {
                val num = resolveDouble(arg("value", 0), dataModel, scope) ?: return JsonPrimitive("")
                val decimals = resolveInt(arg("decimals", 1), dataModel, scope)
                val nf = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
                    if (decimals != null) {
                        minimumFractionDigits = decimals.coerceIn(0, 6)
                        maximumFractionDigits = decimals.coerceIn(0, 6)
                    } else {
                        maximumFractionDigits = 2
                    }
                }
                JsonPrimitive(nf.format(num))
            }
            "formatcurrency" -> {
                val num = resolveDouble(arg("value", 0), dataModel, scope) ?: return JsonPrimitive("")
                val code = resolveString(arg("currency", 1), dataModel, scope, fallback = "USD")
                val nf = NumberFormat.getCurrencyInstance(Locale.getDefault())
                runCatching { nf.currency = Currency.getInstance(code.uppercase()) }
                JsonPrimitive(nf.format(num))
            }
            "pluralize" -> {
                val count = resolveDouble(arg("count", 0) ?: arg("value", 0), dataModel, scope) ?: 0.0
                val singular = resolveString(arg("one", 1) ?: arg("singular", 1), dataModel, scope)
                val plural = resolveString(arg("other", 2) ?: arg("plural", 2), dataModel, scope, fallback = "${singular}s")
                val zero = resolveString(arg("zero", 3), dataModel, scope)
                val chosen = when {
                    count == 0.0 && zero.isNotBlank() -> zero
                    abs(count) == 1.0 -> singular
                    else -> plural
                }
                JsonPrimitive(chosen)
            }
            "required" -> {
                val s = resolveString(arg("value", 0), dataModel, scope)
                JsonPrimitive(s.isNotBlank())
            }
            "email" -> {
                val s = resolveString(arg("value", 0), dataModel, scope).trim()
                JsonPrimitive(s.isEmpty() || emailRegex.matches(s))
            }
            "numeric" -> {
                val s = resolveString(arg("value", 0), dataModel, scope).trim()
                JsonPrimitive(s.isEmpty() || s.toDoubleOrNull() != null)
            }
            "length" -> {
                val s = resolveString(arg("value", 0), dataModel, scope)
                val min = resolveInt(arg("min", 1), dataModel, scope)
                val max = resolveInt(arg("max", 2), dataModel, scope)
                val ok = (min == null || s.length >= min) && (max == null || s.length <= max)
                JsonPrimitive(ok)
            }
            "regex" -> {
                val s = resolveString(arg("value", 0), dataModel, scope)
                val pattern = resolveString(arg("pattern", 1), dataModel, scope)
                if (pattern.isBlank() || pattern.length > 160 || s.length > 2000) {
                    JsonPrimitive(true)
                } else {
                    val ok = runCatching { Regex(pattern).containsMatchIn(s) }.getOrDefault(true)
                    JsonPrimitive(ok)
                }
            }
            "and" -> {
                val values = (argsObj?.get("values") as? JsonArray) ?: argsArr
                val ok = values?.all { resolveBoolean(it, dataModel, scope) } ?: true
                JsonPrimitive(ok)
            }
            "or" -> {
                val values = (argsObj?.get("values") as? JsonArray) ?: argsArr
                val ok = values?.any { resolveBoolean(it, dataModel, scope) } ?: false
                JsonPrimitive(ok)
            }
            "not" -> {
                JsonPrimitive(!resolveBoolean(arg("value", 0), dataModel, scope))
            }
            "eq", "equals" -> {
                val a = resolveString(arg("a", 0) ?: arg("left", 0), dataModel, scope)
                val b = resolveString(arg("b", 1) ?: arg("right", 1), dataModel, scope)
                JsonPrimitive(a == b)
            }
            "neq" -> {
                val a = resolveString(arg("a", 0) ?: arg("left", 0), dataModel, scope)
                val b = resolveString(arg("b", 1) ?: arg("right", 1), dataModel, scope)
                JsonPrimitive(a != b)
            }
            "gt" -> {
                val a = resolveDouble(arg("a", 0) ?: arg("left", 0), dataModel, scope) ?: 0.0
                val b = resolveDouble(arg("b", 1) ?: arg("right", 1), dataModel, scope) ?: 0.0
                JsonPrimitive(a > b)
            }
            "gte" -> {
                val a = resolveDouble(arg("a", 0) ?: arg("left", 0), dataModel, scope) ?: 0.0
                val b = resolveDouble(arg("b", 1) ?: arg("right", 1), dataModel, scope) ?: 0.0
                JsonPrimitive(a >= b)
            }
            "lt" -> {
                val a = resolveDouble(arg("a", 0) ?: arg("left", 0), dataModel, scope) ?: 0.0
                val b = resolveDouble(arg("b", 1) ?: arg("right", 1), dataModel, scope) ?: 0.0
                JsonPrimitive(a < b)
            }
            "lte" -> {
                val a = resolveDouble(arg("a", 0) ?: arg("left", 0), dataModel, scope) ?: 0.0
                val b = resolveDouble(arg("b", 1) ?: arg("right", 1), dataModel, scope) ?: 0.0
                JsonPrimitive(a <= b)
            }
            "add", "sum" -> {
                val values = (argsObj?.get("values") as? JsonArray) ?: argsArr
                val total = values?.sumOf { resolveDouble(it, dataModel, scope) ?: 0.0 }
                    ?: ((resolveDouble(arg("a", 0), dataModel, scope) ?: 0.0) +
                        (resolveDouble(arg("b", 1), dataModel, scope) ?: 0.0))
                JsonPrimitive(total)
            }
            "sub" -> {
                val a = resolveDouble(arg("a", 0), dataModel, scope) ?: 0.0
                val b = resolveDouble(arg("b", 1), dataModel, scope) ?: 0.0
                JsonPrimitive(a - b)
            }
            "mul" -> {
                val a = resolveDouble(arg("a", 0), dataModel, scope) ?: 0.0
                val b = resolveDouble(arg("b", 1), dataModel, scope) ?: 1.0
                JsonPrimitive(a * b)
            }
            "div" -> {
                val a = resolveDouble(arg("a", 0), dataModel, scope) ?: 0.0
                val b = resolveDouble(arg("b", 1), dataModel, scope) ?: 1.0
                JsonPrimitive(if (b == 0.0) 0.0 else a / b)
            }
            else -> JsonNull
        }
    }

    private fun resolveEffectivePointer(raw: String, scope: A2uiBindScope): String {
        if (raw.startsWith("/")) return raw
        val base = scope.itemBasePath?.trimEnd('/')
        return if (!base.isNullOrBlank()) "$base/$raw" else "/$raw"
    }

    private fun splitPointer(pointer: String): List<String> {
        val cleaned = pointer.removePrefix("/")
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split("/").map { token ->
            token.replace("~1", "/").replace("~0", "~")
        }
    }

    private fun setRecursive(
        current: JsonElement?,
        tokens: List<String>,
        index: Int,
        value: JsonElement,
    ): JsonElement {
        if (index >= tokens.size) return value
        val token = tokens[index]
        val nextIdx = token.toIntOrNull()
        return if (current is JsonArray && nextIdx != null && nextIdx in current.indices) {
            val list = current.toMutableList()
            list[nextIdx] = setRecursive(list[nextIdx], tokens, index + 1, value)
            JsonArray(list)
        } else {
            val map = (current as? JsonObject)?.toMutableMap() ?: linkedMapOf()
            map[token] = setRecursive(map[token], tokens, index + 1, value)
            JsonObject(map)
        }
    }
}
