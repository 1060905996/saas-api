package cn.rabyte.alpha.open.api.service.v2.security;

import reactor.core.publisher.Mono;
import reactor.util.context.Context;
import reactor.util.context.ContextView;

/**
 * MCP 请求上下文，基于 Reactor Context 在 WebFlux 链路中传递 app-agent。
 */
public final class McpRequestContext {

    static final String APP_AGENT_KEY = "mcp.app-agent";

    private McpRequestContext() {
    }

    public static Context withAppAgent(String appAgent) {
        return Context.of(APP_AGENT_KEY, appAgent);
    }

    public static Mono<String> getAppAgent() {
        return Mono.deferContextual(McpRequestContext::readAppAgent);
    }

    /**
     * 阻塞读取 app-agent，仅供无法在响应式链路中使用的同步代码调用。
     */
    public static String getAppAgentBlocking() {
        return getAppAgent().blockOptional()
                .orElseThrow(() -> new IllegalStateException("缺少 app-agent"));
    }

    private static Mono<String> readAppAgent(ContextView contextView) {
        if (!contextView.hasKey(APP_AGENT_KEY)) {
            return Mono.error(new IllegalStateException("缺少 app-agent"));
        }
        String appAgent = contextView.get(APP_AGENT_KEY);
        if (appAgent == null || appAgent.isBlank()) {
            return Mono.error(new IllegalStateException("缺少 app-agent"));
        }
        return Mono.just(appAgent.trim());
    }
}
