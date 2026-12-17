package cn.rabyte.alpha.open.api.service.v2.security;

import cn.rabyte.alpha.open.api.service.v2.mcp.config.McpGroupProperties;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class McpKeyGroupAccessServiceTest {

    @Test
    void shouldAllowConfiguredGroupsForKey() {
        McpKeyGroupAccessService service = new McpKeyGroupAccessService(properties());

        assertTrue(service.isGroupAllowed("gic-key", "gic"));
        assertFalse(service.isGroupAllowed("gic-key", "inst"));
        assertEquals(List.of("gic"), service.allowedGroups("gic-key"));
    }

    @Test
    void shouldDefaultToInstGroupWhenKeyNotConfigured() {
        McpKeyGroupAccessService service = new McpKeyGroupAccessService(properties());

        assertTrue(service.isGroupAllowed("unknown-key", "inst"));
        assertFalse(service.isGroupAllowed("unknown-key", "gic"));
        assertFalse(service.isGroupAllowed("unknown-key", "default"));
        assertEquals(List.of("inst"), service.allowedGroups("unknown-key"));
    }

    @Test
    void shouldAllowMultipleConfiguredGroups() {
        McpKeyGroupAccessService service = new McpKeyGroupAccessService(properties());

        assertTrue(service.isGroupAllowed("multi-key", "inst"));
        assertTrue(service.isGroupAllowed("multi-key", "saas"));
        assertFalse(service.isGroupAllowed("multi-key", "gic"));
    }

    @Test
    void shouldSupportCommaSeparatedDefaultGroups() {
        McpGroupProperties properties = new McpGroupProperties();
        properties.setDefaultGroup("inst, default");
        McpKeyGroupAccessService service = new McpKeyGroupAccessService(properties);

        assertTrue(service.isGroupAllowed("unknown-key", "inst"));
        assertTrue(service.isGroupAllowed("unknown-key", "default"));
        assertFalse(service.isGroupAllowed("unknown-key", "gic"));
        assertEquals(List.of("inst", "default"), service.allowedGroups("unknown-key"));
    }

    private static McpGroupProperties properties() {
        McpGroupProperties properties = new McpGroupProperties();
        properties.setDefaultGroup("inst");

        McpGroupProperties.KeyConfig gicKey = new McpGroupProperties.KeyConfig();
        gicKey.setGroups(List.of("gic"));

        McpGroupProperties.KeyConfig multiKey = new McpGroupProperties.KeyConfig();
        multiKey.setGroups(List.of("inst", "saas"));

        Map<String, McpGroupProperties.KeyConfig> keys = new LinkedHashMap<>();
        keys.put("gic-key", gicKey);
        keys.put("multi-key", multiKey);
        properties.setKeys(keys);
        return properties;
    }
}
