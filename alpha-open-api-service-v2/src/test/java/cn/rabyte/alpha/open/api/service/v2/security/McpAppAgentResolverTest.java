package cn.rabyte.alpha.open.api.service.v2.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class McpAppAgentResolverTest {

    @Test
    void shouldPreferAppAgentHeader() {
        assertEquals("app-from-header", McpAppAgentResolver.resolve("app-from-header", "Bearer ignored"));
    }

    @Test
    void shouldParseBearerAuthorization() {
        assertEquals("my-app-id", McpAppAgentResolver.resolve(null, "Bearer my-app-id"));
        assertEquals("my-app-id", McpAppAgentResolver.resolve("", "bearer my-app-id"));
    }

    @Test
    void shouldUseRawAuthorizationWhenNotBearer() {
        assertEquals("raw-token", McpAppAgentResolver.resolve(null, "raw-token"));
    }

    @Test
    void shouldReturnNullWhenMissing() {
        assertNull(McpAppAgentResolver.resolve(null, null));
        assertNull(McpAppAgentResolver.resolve("  ", "Bearer "));
        assertNull(McpAppAgentResolver.resolve(null, "Bearer"));
    }
}
