# Canva MCP in LastChat

Use the [official Canva MCP access guide](https://www.canva.dev/docs/apps/mcp/access/) and
[verification steps](https://www.canva.dev/docs/apps/mcp/verify-app/). The documented
Streamable HTTP endpoint is `https://api.canva.com/connect/v1/mcp`.
An unauthenticated HTTP 401 with an OAuth challenge is expected; it is not a DNS error or a completed sign-in.

The stock build does not include a private Canva OAuth secret. Canva requires a registered application.
A maintainer with an approved **public** client ID metadata document (CIMD) can supply
`-Plastchat.canva.publicClientMetadataUrl=https://YOUR-REGISTERED-HOST/client.json` when building.
The metadata document must identify that same public URL as its client ID and declare the exact
registered LastChat callback `lastchat://mcp-oauth-callback`. Confirm Canva has approved this redirect
before distributing a configured APK. See [Canva's guide to client registration](https://www.canva.dev/blog/developers/canva-mcp-ga/).
If only a **confidential** client is approved, implement a trusted backend instead; never put its secret
in Gradle, the APK, a plugin header, or chat. Without approved public client metadata this build displays
**App setup required** and links to Canva's guide; it does not pretend to be connected.

Unsigned legacy presets migrate without changing their IDs and custom connections are left alone.
Legacy presets with saved client registration, a pending login, or a token stay on their old endpoint.
The user can confirm **Update server** to discard the old *device-local* plugin sign-in and switch endpoints.
No existing credentials are copied to a new server.
