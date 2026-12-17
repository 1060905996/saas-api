package cn.rabyte.alpha.open.api.service.v2.mcp.config;

import org.springframework.boot.context.properties.NestedConfigurationProperty;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MCP 分组配置：按路径暴露不同工具白名单。
 */
@Validated
public class McpGroupProperties {

    private Duration requestTimeout = Duration.ofSeconds(900);

    /**
     * 未在 {@link #keys} 中配置的 app-agent 默认可访问的分组。
     * 支持单个分组（如 {@code inst}）或逗号分隔多个分组（如 {@code inst,default}）。
     */
    private String defaultGroup = "inst";

    @NestedConfigurationProperty
    private Map<String, KeyConfig> keys = new LinkedHashMap<>();

    @NestedConfigurationProperty
    private Map<String, GroupConfig> groups = new LinkedHashMap<>();

    public Duration getRequestTimeout() {
        return requestTimeout;
    }

    public void setRequestTimeout(Duration requestTimeout) {
        this.requestTimeout = requestTimeout;
    }

    public String getDefaultGroup() {
        return defaultGroup;
    }

    public void setDefaultGroup(String defaultGroup) {
        this.defaultGroup = defaultGroup;
    }

    public Map<String, KeyConfig> getKeys() {
        return keys;
    }

    public void setKeys(Map<String, KeyConfig> keys) {
        this.keys = keys != null ? keys : new LinkedHashMap<>();
    }

    public Map<String, GroupConfig> getGroups() {
        return groups;
    }

    public void setGroups(Map<String, GroupConfig> groups) {
        this.groups = groups != null ? groups : new LinkedHashMap<>();
    }

    public static class KeyConfig {

        private List<String> groups = new ArrayList<>();

        public List<String> getGroups() {
            return groups;
        }

        public void setGroups(List<String> groups) {
            this.groups = groups != null ? groups : new ArrayList<>();
        }
    }

    public static class GroupConfig {

        private String path;

        private String serverName;

        private String version = "1.0.0";

        private String instructions;

        private Duration requestTimeout;

        private List<String> tools = new ArrayList<>();

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }

        public String getServerName() {
            return serverName;
        }

        public void setServerName(String serverName) {
            this.serverName = serverName;
        }

        public String getVersion() {
            return version;
        }

        public void setVersion(String version) {
            this.version = version;
        }

        public String getInstructions() {
            return instructions;
        }

        public void setInstructions(String instructions) {
            this.instructions = instructions;
        }

        public Duration getRequestTimeout() {
            return requestTimeout;
        }

        public void setRequestTimeout(Duration requestTimeout) {
            this.requestTimeout = requestTimeout;
        }

        public List<String> getTools() {
            return tools;
        }

        public void setTools(List<String> tools) {
            this.tools = tools != null ? tools : new ArrayList<>();
        }
    }
}
