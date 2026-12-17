package cn.rabyte.alpha.open.api.service.v2.mcp.tools;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.AsyncToolSpecification;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 启动时一次性索引全部 MCP 工具，分组配置按名称 O(1) 解析白名单。
 */
public final class McpToolCatalog {

    private final Map<String, AsyncToolSpecification> toolsByName;

    public McpToolCatalog(List<AsyncToolSpecification> specifications) {
        Map<String, AsyncToolSpecification> indexed = new LinkedHashMap<>();
        for (AsyncToolSpecification specification : specifications) {
            String name = specification.tool().name();
            if (indexed.containsKey(name)) {
                throw new IllegalStateException("Duplicate MCP tool name: " + name);
            }
            indexed.put(name, specification);
        }
        this.toolsByName = Map.copyOf(indexed);
    }

    public List<AsyncToolSpecification> resolve(String groupKey, List<String> requestedTools) {
        if (requestedTools == null || requestedTools.isEmpty()) {
            throw new IllegalStateException("MCP group '" + groupKey + "' must declare at least one tool");
        }
        List<AsyncToolSpecification> resolved = new ArrayList<>(requestedTools.size());
        for (String toolName : requestedTools) {
            AsyncToolSpecification specification = toolsByName.get(toolName);
            if (specification == null) {
                throw new IllegalStateException(
                        "Unknown MCP tool '" + toolName + "' in group '" + groupKey + "'. Available: "
                                + toolsByName.keySet());
            }
            resolved.add(specification);
        }
        return List.copyOf(resolved);
    }

    public Set<String> availableToolNames() {
        return toolsByName.keySet();
    }

    public int size() {
        return toolsByName.size();
    }
}