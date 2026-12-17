package cn.rabyte.alpha.open.api.service.v2.security;

import cn.rabyte.alpha.open.api.service.v2.mcp.config.McpGroupProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 基于 app-agent（key）控制 MCP 分组访问权限。
 */
@Component
public class McpKeyGroupAccessService {

    private final McpGroupProperties groupProperties;

    public McpKeyGroupAccessService(McpGroupProperties groupProperties) {
        this.groupProperties = groupProperties;
    }

    public boolean isGroupAllowed(String appAgent, String groupKey) {
        return allowedGroups(appAgent).contains(groupKey);
    }

    public List<String> allowedGroups(String appAgent) {
        McpGroupProperties.KeyConfig keyConfig = groupProperties.getKeys().get(appAgent);
        if (keyConfig != null && !keyConfig.getGroups().isEmpty()) {
            return List.copyOf(keyConfig.getGroups());
        }
        return resolveDefaultGroups(groupProperties.getDefaultGroup());
    }

    private static List<String> resolveDefaultGroups(String defaultGroup) {
        if (!StringUtils.hasText(defaultGroup)) {
            return List.of("inst");
        }
        List<String> groups = new ArrayList<>();
        for (String part : defaultGroup.split(",")) {
            String group = part.trim();
            if (!group.isEmpty()) {
                groups.add(group);
            }
        }
        if (groups.isEmpty()) {
            return List.of("inst");
        }
        return List.copyOf(groups);
    }
}
