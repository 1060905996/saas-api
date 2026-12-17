package cn.rabyte.alpha.open.api.service.v2.security;

import cn.rabyte.alpha.open.api.service.v2.mcp.config.McpGroupProperties;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class McpGroupPathMatcherTest {

    @Test
    void shouldResolveGroupByLongestMatchingPath() {
        McpGroupPathMatcher matcher = new McpGroupPathMatcher(properties(), "/alpha");

        assertEquals(Optional.of("gic"), matcher.resolveGroupKey("/alpha/mcp/gic"));
        assertEquals(Optional.of("inst"), matcher.resolveGroupKey("/alpha/mcp/inst"));
        assertEquals(Optional.of("default"), matcher.resolveGroupKey("/alpha/mcp"));
    }

    @Test
    void shouldResolveGroupForSubPaths() {
        McpGroupPathMatcher matcher = new McpGroupPathMatcher(properties(), "/alpha");

        assertEquals(Optional.of("gic"), matcher.resolveGroupKey("/alpha/mcp/gic/messages"));
    }

    @Test
    void shouldReturnEmptyForUnknownMcpPath() {
        McpGroupPathMatcher matcher = new McpGroupPathMatcher(properties(), "/alpha");

        assertEquals(Optional.empty(), matcher.resolveGroupKey("/alpha/mcp/unknown"));
    }

    private static McpGroupProperties properties() {
        McpGroupProperties properties = new McpGroupProperties();
        Map<String, McpGroupProperties.GroupConfig> groups = new LinkedHashMap<>();

        McpGroupProperties.GroupConfig gic = new McpGroupProperties.GroupConfig();
        gic.setPath("/mcp/gic");
        groups.put("gic", gic);

        McpGroupProperties.GroupConfig inst = new McpGroupProperties.GroupConfig();
        inst.setPath("/mcp/inst");
        groups.put("inst", inst);

        McpGroupProperties.GroupConfig defaults = new McpGroupProperties.GroupConfig();
        defaults.setPath("/mcp");
        groups.put("default", defaults);

        properties.setGroups(groups);
        return properties;
    }
}
