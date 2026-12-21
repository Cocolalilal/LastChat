package me.rerere.rikkahub.ui.pages.setting

import me.rerere.rikkahub.data.ai.mcp.McpAuthMode
import me.rerere.rikkahub.data.ai.mcp.McpCommonOptions
import me.rerere.rikkahub.data.ai.mcp.McpServerConfig
import me.rerere.rikkahub.data.ai.mcp.endpointUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingMcpConfigTest {
    @Test
    fun normalizeMcpConfigDisablesUnsignedOAuthAndTrimsFields() {
        val raw = McpServerConfig.StreamableHTTPServer(
            commonOptions = McpCommonOptions(
                enable = true,
                name = "  My Custom MCP  ",
                headers = listOf("  X-Test  " to "  value  ", "   " to "ignored"),
                authMode = McpAuthMode.OAUTH,
            ),
            url = "  https://mcp.example.com/mcp  ",
        )

        val unsigned = normalizeMcpConfig(raw, hasOAuthCredentials = false)
        assertEquals("My Custom MCP", unsigned.commonOptions.name)
        assertEquals("https://mcp.example.com/mcp", unsigned.endpointUrl)
        assertEquals(listOf("X-Test" to "value"), unsigned.commonOptions.headers)
        assertFalse(unsigned.commonOptions.enable)

        val signedIn = normalizeMcpConfig(raw, hasOAuthCredentials = true)
        assertTrue(signedIn.commonOptions.enable)
    }

    @Test
    fun parseMcpServersFromJsonSupportsOAuthAndComposioPresetInference() {
        val parsed = parseMcpServersFromJson(
            """
            {
              "mcpServers": {
                "composio": {
                  "url": "https://connect.composio.dev/mcp"
                },
                "customOAuth": {
                  "url": "https://custom.example.com/mcp",
                  "auth": "oauth"
                },
                "customApiKey": {
                  "url": "https://connect.composio.dev/mcp",
                  "headers": {
                    "x-consumer-api-key": "ck_123"
                  }
                }
              }
            }
            """.trimIndent()
        ).associateBy { it.commonOptions.name }

        val composio = parsed.getValue("composio")
        assertEquals(McpAuthMode.OAUTH, composio.commonOptions.authMode)
        assertEquals("composio", composio.commonOptions.presetId)
        assertFalse(composio.commonOptions.enable)

        val customOAuth = parsed.getValue("customOAuth")
        assertEquals(McpAuthMode.OAUTH, customOAuth.commonOptions.authMode)
        assertFalse(customOAuth.commonOptions.enable)

        val customApiKey = parsed.getValue("customApiKey")
        assertEquals(McpAuthMode.CUSTOM_HEADERS, customApiKey.commonOptions.authMode)
        assertTrue(customApiKey.commonOptions.enable)
        assertEquals(listOf("x-consumer-api-key" to "ck_123"), customApiKey.commonOptions.headers)
    }
}
