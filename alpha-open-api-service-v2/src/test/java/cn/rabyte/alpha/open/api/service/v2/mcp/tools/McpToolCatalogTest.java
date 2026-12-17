package cn.rabyte.alpha.open.api.service.v2.mcp.tools;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.AsyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class McpToolCatalogTest {

    @Test
    void shouldResolveConfiguredTools() {
        McpToolCatalog catalog = new McpToolCatalog(List.of(
                tool("hello"),
                tool("qa-text"),
                tool("watchlist")));

        List<AsyncToolSpecification> resolved = catalog.resolve("saas", List.of("hello", "qa-text"));

        assertEquals(2, resolved.size());
        assertEquals("hello", resolved.get(0).tool().name());
        assertEquals("qa-text", resolved.get(1).tool().name());
    }

    @Test
    void shouldRejectUnknownToolName() {
        McpToolCatalog catalog = new McpToolCatalog(List.of(tool("hello")));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> catalog.resolve("saas", List.of("missing-tool")));

        assertTrue(exception.getMessage().contains("missing-tool"));
    }

    @Test
    void shouldRejectDuplicateToolRegistration() {
        assertThrows(IllegalStateException.class, () -> new McpToolCatalog(List.of(
                tool("hello"),
                tool("hello"))));
    }

    private static AsyncToolSpecification tool(String name) {
        return AsyncToolSpecification.builder()
                .tool(McpSchema.Tool.builder().name(name).description(name).build())
                .callHandler((exchange, request) -> Mono.empty())
                .build();
    }
}
