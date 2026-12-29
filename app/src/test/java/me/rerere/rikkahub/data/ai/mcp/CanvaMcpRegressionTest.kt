package me.rerere.rikkahub.data.ai.mcp

import java.net.UnknownHostException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import me.rerere.rikkahub.data.datastore.migration.migrateCanvaServersJson
import me.rerere.rikkahub.ui.pages.setting.parseMcpServersFromJson
import org.junit.Assert.*
import org.junit.Test

class CanvaMcpRegressionTest {
    private val id = "00000000-0000-0000-0000-000000000123"
    private val before = """{"type":"streamable_http","id":"$id","url":"https://mcp.canva.com/mcp",
        "commonOptions":{"presetId":"canva","name":"My designs","enable":true,"headers":[],"authMode":"OAUTH",
        "tools":[{"enable":true,"name":"old"}]},"newerField":"keep"}""".trimIndent()

    @Test fun newPresetUsesDocumentedUrlAndStaysOffUntilSignIn() {
        val c = POPULAR_MCP_CONNECTIONS.single { it.id == "canva" }.createConfig()
        assertEquals("https://api.canva.com/connect/v1/mcp", c.url)
        assertEquals(McpAuthMode.OAUTH, c.commonOptions.authMode)
        assertFalse(c.commonOptions.enable)
        assertTrue(CanvaMcp.needsSetup(c, ""))
        assertFalse(CanvaMcp.needsSetup(c, "https://publisher.example/client.json"))
        assertNull(CanvaMcp.publicClientId("not-a-public-url"))
        assertNull(CanvaMcp.publicClientId("https://publisher.example/client.json?key=test"))
        assertNull(CanvaMcp.publicClientId("http://publisher.example/client.json"))
    }

    @Test fun datastoreMigratesOnlyBareLegacyResourceAndPreservesEntryAndUnknownFields() {
        val custom = """{"type":"future_type","unknown":"keep this"}"""
        val result = checkNotNull(migrateCanvaServersJson("[$before,$custom]") { false })
        val list = Json.parseToJsonElement(result).jsonArray
        val row = list[0].jsonObject
        assertEquals(id, row["id"]?.jsonPrimitive?.content)
        assertEquals(CanvaMcp.ENDPOINT, row["url"]?.jsonPrimitive?.content)
        assertEquals("keep", row["newerField"]?.jsonPrimitive?.content)
        assertEquals("My designs", row.getValue("commonOptions").jsonObject["name"]?.jsonPrimitive?.content)
        assertEquals("false", row.getValue("commonOptions").jsonObject["enable"]?.jsonPrimitive?.content)
        assertTrue(row.getValue("commonOptions").jsonObject.getValue("tools").jsonArray.isEmpty())
        assertEquals(Json.parseToJsonElement(custom), list[1])
        assertNull(migrateCanvaServersJson(result) { false })
    }

    @Test fun existingRegistrationSessionTokenOrUnreadableStateNeverChangesOrigin() {
        assertNull(migrateCanvaServersJson("[$before]") { true })
        assertNull(migrateCanvaServersJson("[$before]") { error("store locked") })
    }

    @Test fun avoidsCustomHeadersSseCustomAuthLookalikesAndDifferentPreset() {
        listOf(before.replace("https://mcp.canva.com/mcp", "https://mcp.canva.com.evil.example/mcp"),
            before.replace("https://mcp.canva.com/mcp", "https://mcp.canva.com/mcp?view=custom"),
            before.replace("streamable_http", "sse"), before.replace("OAUTH", "CUSTOM_HEADERS"),
            before.replace("\"presetId\":\"canva\"", "\"presetId\":\"other\""),
            before.replace("\"headers\":[]", """"headers":[{"first":"X-Custom","second":"test"}]"""))
            .forEach { original -> assertNull(migrateCanvaServersJson("[$original]") { false }) }
    }

    @Test fun realJsonImportUsesCurrentResourceOnlyForPlainOAuth() {
        val raw = """{"mcpServers":{
          "My designs":{"url":"https://mcp.canva.com/mcp/"},
          "Custom":{"url":"https://mcp.canva.com/mcp","auth":"headers","headers":{"X-Test":"example"}},
          "Custom SSE":{"url":"https://mcp.canva.com/mcp","type":"sse","auth":"oauth"}
        }}"""
        val (preset, custom, sse) = parseMcpServersFromJson(raw)
        assertEquals(CanvaMcp.ENDPOINT, preset.endpointUrl)
        assertEquals("canva", preset.commonOptions.presetId)
        assertFalse(preset.commonOptions.enable)
        assertEquals(CanvaMcp.LEGACY, custom.endpointUrl)
        assertEquals(listOf("X-Test" to "example"), custom.commonOptions.headers)
        assertEquals(CanvaMcp.LEGACY, sse.endpointUrl)
    }

    @Test fun wrappedDnsIsRetryableNetworkIssueNotAnOAuthRejection() {
        val network = IllegalStateException("wrapper", UnknownHostException("server")).asMcpSignInError()
        assertTrue(network.networkUnreachable)
        assertTrue(network.message.contains("retry"))
        assertFalse(IllegalStateException("login was declined").asMcpSignInError().networkUnreachable)
        assertTrue(UnknownHostException("server").asMcpConnectionError("connect failed").networkUnreachable)
        assertFalse(IllegalStateException("HTTP 403").asMcpConnectionError("connect failed").networkUnreachable)
    }
}
