package cn.rabyte.alpha.open.api.service.v2.security;

import cn.rabyte.alpha.open.api.service.v2.support.McpLogHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Optional;

/**
 * MCP / Open API v2 请求鉴权：从 app-agent 或 Authorization: Bearer {appId} 解析凭证，
 * 并按 key 配置限制可访问的 MCP 分组。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AppAgentAuthWebFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(AppAgentAuthWebFilter.class);

    private final McpGroupPathMatcher groupPathMatcher;
    private final McpKeyGroupAccessService keyGroupAccessService;

    public AppAgentAuthWebFilter(
            McpGroupPathMatcher groupPathMatcher,
            McpKeyGroupAccessService keyGroupAccessService) {
        this.groupPathMatcher = groupPathMatcher;
        this.keyGroupAccessService = keyGroupAccessService;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (isOAuthProtectedResourceMetadataProbe(exchange.getRequest().getMethod(), path)) {
            // 本服务使用 app-agent key，不提供 OAuth。显式返回 404，避免请求落到静态资源处理器并产生异常堆栈。
            exchange.getResponse().setStatusCode(HttpStatus.NOT_FOUND);
            return exchange.getResponse().setComplete();
        }
        if (!requiresAuth(path)) {
            return chain.filter(exchange);
        }

        String method = exchange.getRequest().getMethod().name();
        String appAgent = McpAppAgentResolver.resolve(
                exchange.getRequest().getHeaders().getFirst(McpAppAgentResolver.APP_AGENT_HEADER),
                exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION));

        if (appAgent == null) {
            HttpHeaders headers = exchange.getRequest().getHeaders();
            boolean hasAppAgentHeader = headers.containsHeader(McpAppAgentResolver.APP_AGENT_HEADER);
            boolean hasAuthorization = headers.containsHeader(HttpHeaders.AUTHORIZATION);
            log.warn("[MCP] 鉴权失败: 缺少 app-agent 或 Authorization, method={}, path={}, hasAppAgentHeader={}, hasAuthorization={}",
                    method, path, hasAppAgentHeader, hasAuthorization);
            exchange.getResponse().setStatusCode(HttpStatusCode.valueOf(401));
            return exchange.getResponse().setComplete();
        }

        Optional<String> groupKey = groupPathMatcher.resolveGroupKey(path);
        if (groupKey.isPresent() && !keyGroupAccessService.isGroupAllowed(appAgent, groupKey.get())) {
            log.warn("[MCP] 分组权限拒绝 method={}, path={}, app-agent={}, group={}, allowedGroups={}",
                    method, path, appAgent, groupKey.get(), keyGroupAccessService.allowedGroups(appAgent));
            exchange.getResponse().setStatusCode(HttpStatusCode.valueOf(403));
            return exchange.getResponse().setComplete();
        }

        long startMs = System.currentTimeMillis();
        log.info("[MCP] 请求开始 method={}, path={}, app-agent={}", method, path, appAgent);

        return chain.filter(exchange)
                .contextWrite(McpRequestContext.withAppAgent(appAgent))
                .doOnSuccess(ignored -> log.info(
                        "[MCP] 请求完成 method={}, path={}, app-agent={}, httpStatus={}, elapsedMs={}",
                        method, path, appAgent, resolveHttpStatus(exchange), System.currentTimeMillis() - startMs))
                .doOnError(ex -> log.error(
                        "[MCP] 请求异常 method={}, path={}, app-agent={}, httpStatus={}, elapsedMs={}, error={}",
                        method, path, appAgent, resolveHttpStatus(exchange),
                        System.currentTimeMillis() - startMs,
                        McpLogHelper.describeThrowable(ex),
                        ex));
    }

    private static int resolveHttpStatus(ServerWebExchange exchange) {
        HttpStatusCode statusCode = exchange.getResponse().getStatusCode();
        return statusCode != null ? statusCode.value() : -1;
    }

    private static boolean requiresAuth(String path) {
        return path.contains("/mcp") || path.contains("/open-api/v2/paipai");
    }

    static boolean isOAuthProtectedResourceMetadataProbe(HttpMethod method, String path) {
        return HttpMethod.GET.equals(method)
                && path != null
                && path.contains("/.well-known/oauth-protected-resource");
    }
}
