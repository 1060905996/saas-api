package cn.rabyte.alpha.open.api.service.v2.security;

import cn.rabyte.alpha.open.api.service.v2.mcp.config.McpGroupProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 将 MCP 请求路径解析为分组 key（如 gic、inst）。
 */
@Component
public class McpGroupPathMatcher {

    private final String basePath;
    private final List<GroupPathEntry> entries;

    public McpGroupPathMatcher(
            McpGroupProperties groupProperties,
            @Value("${spring.webflux.base-path:}") String basePath) {
        this.basePath = basePath;
        this.entries = buildEntries(groupProperties.getGroups());
    }

    public Optional<String> resolveGroupKey(String requestPath) {
        if (!StringUtils.hasText(requestPath)) {
            return Optional.empty();
        }
        String normalizedPath = stripBasePath(requestPath, basePath);
        for (GroupPathEntry entry : entries) {
            if (matches(normalizedPath, entry.normalizedPath())) {
                return Optional.of(entry.groupKey());
            }
        }
        return Optional.empty();
    }

    private static List<GroupPathEntry> buildEntries(Map<String, McpGroupProperties.GroupConfig> groups) {
        List<GroupPathEntry> built = new ArrayList<>();
        for (Map.Entry<String, McpGroupProperties.GroupConfig> entry : groups.entrySet()) {
            McpGroupProperties.GroupConfig config = entry.getValue();
            if (config == null || !StringUtils.hasText(config.getPath())) {
                continue;
            }
            built.add(new GroupPathEntry(entry.getKey(), normalizePath(config.getPath())));
        }
        built.sort(Comparator.comparingInt((GroupPathEntry entry) -> entry.normalizedPath().length()).reversed());
        return List.copyOf(built);
    }

    static String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            return "/";
        }
        String normalized = path.trim();
        if (!normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }
        while (normalized.length() > 1 && normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    static String stripBasePath(String requestPath, String basePath) {
        String normalizedRequestPath = normalizePath(requestPath);
        if (!StringUtils.hasText(basePath)) {
            return normalizedRequestPath;
        }
        String normalizedBasePath = normalizePath(basePath);
        if (normalizedRequestPath.equals(normalizedBasePath)) {
            return "/";
        }
        if (normalizedRequestPath.startsWith(normalizedBasePath + "/")) {
            return normalizedRequestPath.substring(normalizedBasePath.length());
        }
        return normalizedRequestPath;
    }

    private static boolean matches(String requestPath, String groupPath) {
        if (requestPath.equals(groupPath)) {
            return true;
        }
        return requestPath.startsWith(groupPath + "/");
    }

    private record GroupPathEntry(String groupKey, String normalizedPath) {
    }
}
