package cn.rabyte.alpha.open.api.service.v2.security;

/**
 * 解析 MCP 请求的 app-agent：优先 app-agent 头，否则从 Authorization 提取。
 */
public final class McpAppAgentResolver {

    static final String APP_AGENT_HEADER = "app-agent";

    private McpAppAgentResolver() {
    }

    /**
     * @param appAgentHeader {@code app-agent} 请求头
     * @param authorization  {@code Authorization} 请求头
     * @return 有效的 app-agent 值；无法解析时返回 null
     */
    public static String resolve(String appAgentHeader, String authorization) {
        if (appAgentHeader != null && !appAgentHeader.isBlank()) {
            return appAgentHeader.trim();
        }
        return resolveAuthorizationValueForAppAgent(authorization);
    }

    /**
     * {@code Bearer xxx} 返回 xxx；否则返回 Authorization 原始内容（trim）。
     */
    static String resolveAuthorizationValueForAppAgent(String authorization) {
        if (authorization == null) {
            return null;
        }
        String value = authorization.trim();
        if (value.isEmpty()) {
            return null;
        }
        if (value.regionMatches(true, 0, "Bearer", 0, 6)) {
            if (value.length() == 6) {
                return null;
            }
            if (value.length() >= 7 && Character.isWhitespace(value.charAt(6))) {
                String token = value.substring(7).trim();
                return token.isEmpty() ? null : token;
            }
        }
        return value;
    }
}
