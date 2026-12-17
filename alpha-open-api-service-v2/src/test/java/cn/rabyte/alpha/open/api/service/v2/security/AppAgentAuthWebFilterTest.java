package cn.rabyte.alpha.open.api.service.v2.security;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppAgentAuthWebFilterTest {

    @Test
    void shouldRecognizeOAuthProtectedResourceMetadataGetProbe() {
        assertTrue(AppAgentAuthWebFilter.isOAuthProtectedResourceMetadataProbe(
                HttpMethod.GET, "/alpha/mcp/.well-known/oauth-protected-resource"));
        assertTrue(AppAgentAuthWebFilter.isOAuthProtectedResourceMetadataProbe(
                HttpMethod.GET, "/.well-known/oauth-protected-resource/alpha/mcp"));
    }

    @Test
    void shouldNotTreatMcpRequestsAsOAuthMetadataProbe() {
        assertFalse(AppAgentAuthWebFilter.isOAuthProtectedResourceMetadataProbe(
                HttpMethod.POST, "/alpha/mcp/.well-known/oauth-protected-resource"));
        assertFalse(AppAgentAuthWebFilter.isOAuthProtectedResourceMetadataProbe(
                HttpMethod.GET, "/alpha/mcp/saas"));
    }
}
