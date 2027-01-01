package me.rerere.memory.provider

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * Semantic version used by packages and storage migrations.
 */
@Serializable
data class SemVer(
    val major: Int,
    val minor: Int,
    val patch: Int,
) : Comparable<SemVer> {
    override fun compareTo(other: SemVer): Int =
        compareValuesBy(this, other, SemVer::major, SemVer::minor, SemVer::patch)

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        val V1_0_0 = SemVer(1, 0, 0)

        fun parse(raw: String): SemVer {
            val parts = raw.trim().split('.')
            require(parts.size == 3) { "Invalid SemVer: '$raw'" }
            return SemVer(
                major = parts[0].toInt(),
                minor = parts[1].toInt(),
                patch = parts[2].toInt(),
            )
        }
    }
}

/**
 * User-chosen guardrails (Principle 2: User Control).
 * All limits and confirmations are optional and off by default unless the user opts in.
 */
@Serializable
data class UserLimits(
    val maxWaitBeforeReplyMs: Long? = null,
    val dailySpendUsd: Double? = null,
    val maxCallsPerAgentRun: Int? = null,
    val maxPromptTokens: Int? = null,
    val askBeforeDeletes: Boolean = false,
    val protectUserEditedMemories: Boolean = false,
    val blockSuspectedInjection: Boolean = false,
    val askBeforeFictionToRealWrite: Boolean = false,
)

@Serializable
enum class RemoteMemoryProtocol {
    @SerialName("mcp")
    MCP,

    @SerialName("http")
    HTTP,
}

/**
 * Serializable configuration for a memory system attached to an assistant.
 * Mirrors `ProviderSetting` in `:ai`.
 */
@Serializable
sealed class MemoryProviderSetting {
    abstract val packageId: String
    abstract val enabled: Boolean
    abstract val grantedPermissions: Set<String>
    abstract val userConfig: JsonObject
    abstract val userLimits: UserLimits

    @Serializable
    @SerialName("packaged")
    data class Packaged(
        override val packageId: String,
        val version: SemVer = SemVer.V1_0_0,
        val hash: String = "",
        override val enabled: Boolean = true,
        override val grantedPermissions: Set<String> = emptySet(),
        override val userConfig: JsonObject = JsonObject(emptyMap()),
        val overlay: JsonObject = JsonObject(emptyMap()),
        override val userLimits: UserLimits = UserLimits(),
    ) : MemoryProviderSetting()

    @Serializable
    @SerialName("remote")
    data class Remote(
        override val packageId: String,
        val name: String,
        val endpointUrl: String,
        val protocol: RemoteMemoryProtocol = RemoteMemoryProtocol.MCP,
        val headers: Map<String, String> = emptyMap(),
        override val enabled: Boolean = true,
        override val grantedPermissions: Set<String> = emptySet(),
        override val userConfig: JsonObject = JsonObject(emptyMap()),
        override val userLimits: UserLimits = UserLimits(),
    ) : MemoryProviderSetting()
}
