package me.rerere.rikkahub.data.ai.mcp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class McpOAuthDiscoveryTest {
    @Test
    fun recognizesNotionForItsAppCallbackCompatibilityPath() {
        assertTrue(isNotionMcpResource("https://mcp.notion.com/mcp"))
        assertTrue(isNotionMcpResource("https://MCP.NOTION.COM/mcp"))
        assertFalse(isNotionMcpResource("https://mcp.linear.app/mcp"))
    }

    @Test
    fun readsQuotedResourceMetadataFromChallenge() {
        val result = parseMcpResourceMetadataHeader(
            mapOf(
                "WWW-Authenticate" to listOf(
                    "Bearer realm=\"OAuth\", resource_metadata=\"https://mcp.example.com/.well-known/oauth-protected-resource/mcp\", error=\"invalid_token\""
                )
            )
        )

        assertEquals(
            "https://mcp.example.com/.well-known/oauth-protected-resource/mcp",
            result,
        )
    }

    @Test
    fun readsUnquotedResourceMetadataAndHeaderNameCaseInsensitively() {
        val result = parseMcpResourceMetadataHeader(
            mapOf(
                "Www-Authenticate" to listOf(
                    "Bearer resource_metadata=https://mcp.example.com/.well-known/oauth-protected-resource"
                )
            )
        )

        assertEquals(
            "https://mcp.example.com/.well-known/oauth-protected-resource",
            result,
        )
    }

    @Test
    fun rejectsInsecureResourceMetadataLocation() {
        val result = parseMcpResourceMetadataHeader(
            mapOf("WWW-Authenticate" to listOf("Bearer resource_metadata=\"http://example.com/metadata\""))
        )

        assertNull(result)
    }

    @Test
    fun resolvesClientNamesForFigmaAndDefaultEndpoints() {
        val figmaNames = resolveOAuthClientNames("https://api.figma.com/v1/oauth/mcp/register")
        assertEquals(listOf("Claude", "Cursor", "VS Code", "LastChat"), figmaNames)

        val defaultNames = resolveOAuthClientNames("https://mcp.linear.app/register")
        assertEquals(listOf("LastChat", "Claude", "Cursor"), defaultNames)
    }

    @Test
    fun extractsScopesAndResourceMetadataFromAuthChallenge() {
        val challenge = parseMcpAuthChallenge(
            mapOf(
                "WWW-Authenticate" to listOf(
                    """Bearer error="unauthorized", resource_metadata="https://connect.composio.dev/.well-known/oauth-protected-resource", scope="openid profile email""""
                )
            )
        )

        assertEquals(
            "https://connect.composio.dev/.well-known/oauth-protected-resource",
            challenge.resourceMetadataUrl,
        )
        assertEquals(listOf("openid", "profile", "email"), challenge.scopes)
    }

    @Test
    fun allowsHttpsAndLoopbackHttpForOAuthUrls() {
        assertTrue(isAllowedOAuthUrl("https://connect.composio.dev/mcp"))
        assertTrue(isAllowedOAuthUrl("http://127.0.0.1:8080/mcp"))
        assertTrue(isAllowedOAuthUrl("http://localhost:3000/mcp"))
        assertFalse(isAllowedOAuthUrl("http://example.com/mcp"))
        assertFalse(isAllowedOAuthUrl("ftp://example.com/mcp"))
    }

    @Test
    fun selectsCompatibleTokenEndpointAuthMethod() {
        assertEquals("none", selectTokenEndpointAuthMethod(listOf("client_secret_basic", "none")))
        assertEquals("client_secret_post", selectTokenEndpointAuthMethod(listOf("client_secret_basic", "client_secret_post")))
        assertEquals("client_secret_basic", selectTokenEndpointAuthMethod(listOf("client_secret_basic")))
    }

    @Test
    fun buildsRfc6749BasicAuthHeader() {
        assertEquals(
            "Basic Y2xpZW50SWQ6c2VjcmV0JTJGVmFsdWU=",
            buildBasicAuthHeader("clientId", "secret/Value"),
        )
    }
}
