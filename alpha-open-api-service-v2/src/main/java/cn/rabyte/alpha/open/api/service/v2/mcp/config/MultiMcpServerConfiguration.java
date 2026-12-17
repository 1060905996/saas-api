package cn.rabyte.alpha.open.api.service.v2.mcp.config;

import cn.rabyte.alpha.open.api.service.v2.mcp.tools.McpToolCatalog;
import cn.rabyte.alpha.open.api.service.v2.support.NacosConfigLogger;
import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpServer.StatelessAsyncSpecification;
import io.modelcontextprotocol.server.McpStatelessAsyncServer;
import io.modelcontextprotocol.server.McpStatelessServerFeatures.AsyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.Implementation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.server.webflux.transport.WebFluxStatelessServerTransport;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.spring.AsyncMcpAnnotationProviders;
import org.springframework.ai.mcp.server.common.autoconfigure.annotations.McpServerAnnotationScannerAutoConfiguration.ServerMcpAnnotatedBeans;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 按 Nacos 配置动态注册多个无状态 MCP Server，并按分组暴露不同工具白名单。
 */
@Configuration(proxyBeanMethods = false)
public class MultiMcpServerConfiguration {

    private static final Logger log = LoggerFactory.getLogger(MultiMcpServerConfiguration.class);

    @Bean
    @Lazy
    McpToolCatalog mcpToolCatalog(
            ServerMcpAnnotatedBeans annotatedBeans,
            @Qualifier("toolSpecs") ObjectProvider<List<AsyncToolSpecification>> toolSpecsProvider,
            @Qualifier("asyncTools") ObjectProvider<List<AsyncToolSpecification>> asyncToolsProvider) {

        List<AsyncToolSpecification> specifications = new ArrayList<>();
        toolSpecsProvider.ifAvailable(specifications::addAll);
        if (specifications.isEmpty()) {
            asyncToolsProvider.ifAvailable(specifications::addAll);
        }
        if (specifications.isEmpty()) {
            specifications.addAll(AsyncMcpAnnotationProviders.statelessToolSpecifications(
                    annotatedBeans.getBeansByAnnotation(McpTool.class)));
        }
        if (specifications.isEmpty()) {
            throw new IllegalStateException(
                    "[MCP] 未发现任何 @McpTool，请确认 spring.ai.mcp.server.protocol=STATELESS、"
                            + "annotation-scanner.enabled=true，且工具类已被 Spring 扫描");
        }
        log.info("[MCP] 工具目录初始化 count={}, names sample={}",
                specifications.size(),
                specifications.stream().limit(5).map(spec -> spec.tool().name()).toList());
        return new McpToolCatalog(specifications);
    }

    @Bean
    @Lazy
    McpGroupServerRegistry mcpGroupServerRegistry(
            Environment environment,
            McpGroupProperties groupProperties,
            McpToolCatalog toolCatalog,
            @Qualifier("mcpServerJsonMapper") JsonMapper jsonMapper) {

        McpGroupProperties resolvedGroups = resolveGroupProperties(environment, groupProperties);
        if (resolvedGroups.getGroups().isEmpty()) {
            log.error("[MCP] mcp.groups is empty, beanBoundGroups={}, running Nacos diagnostics",
                    groupProperties.getGroups().size());
            NacosConfigLogger.logDiagnostics(environment, "mcp-groups-empty");
            boolean hasSaasPath = environment.containsProperty("mcp.groups.saas.path");
            throw new IllegalStateException(
                    "mcp.groups must not be empty (env mcp.groups.saas.path present=" + hasSaasPath + ")");
        }
        log.info("[MCP] 已加载分组配置 groups={}", resolvedGroups.getGroups().keySet());

        JacksonMcpJsonMapper mcpJsonMapper = new JacksonMcpJsonMapper(jsonMapper);
        List<RouterFunction<?>> routerFunctions = new ArrayList<>();
        List<McpStatelessAsyncServer> servers = new ArrayList<>();
        List<WebFluxStatelessServerTransport> transports = new ArrayList<>();

        for (Map.Entry<String, McpGroupProperties.GroupConfig> entry : resolvedGroups.getGroups().entrySet()) {
            String groupKey = entry.getKey();
            McpGroupProperties.GroupConfig groupConfig = entry.getValue();
            validateGroupConfig(groupKey, groupConfig);

            String endpoint = normalizePath(groupConfig.getPath());
            List<AsyncToolSpecification> groupTools = toolCatalog.resolve(groupKey, groupConfig.getTools());
            Duration requestTimeout = resolveRequestTimeout(resolvedGroups, groupConfig);

            WebFluxStatelessServerTransport transport = WebFluxStatelessServerTransport.builder()
                    .jsonMapper(mcpJsonMapper)
                    .messageEndpoint(endpoint)
                    .build();

            McpStatelessAsyncServer server = buildStatelessAsyncServer(transport, groupConfig, groupTools, requestTimeout);
            routerFunctions.add(transport.getRouterFunction());
            transports.add(transport);
            servers.add(server);

            log.info("[MCP] 注册无状态分组 group={}, path={}, serverName={}, tools={}",
                    groupKey, endpoint, groupConfig.getServerName(), groupConfig.getTools());
        }

        RouterFunctions.Builder routerBuilder = RouterFunctions.route();
        for (RouterFunction<?> routerFunction : routerFunctions) {
            routerBuilder.add(routerFunction);
        }

        List<String> registeredPaths = resolvedGroups.getGroups().values().stream()
                .map(McpGroupProperties.GroupConfig::getPath)
                .map(MultiMcpServerConfiguration::normalizePath)
                .toList();
        log.info("[MCP] 无状态路由注册完成，共 {} 个分组，路径={}", registeredPaths.size(), registeredPaths);

        return new McpGroupServerRegistry(routerBuilder.build(), servers, transports);
    }

    @Bean(name = "webFluxStatelessServerRouterFunction")
    RouterFunction<?> webFluxStatelessServerRouterFunction(McpGroupServerRegistry registry) {
        return registry.routerFunction();
    }

    private static McpStatelessAsyncServer buildStatelessAsyncServer(
            WebFluxStatelessServerTransport transport,
            McpGroupProperties.GroupConfig groupConfig,
            List<AsyncToolSpecification> groupTools,
            Duration requestTimeout) {

        Implementation serverInfo = new Implementation(groupConfig.getServerName(), groupConfig.getVersion());

        McpSchema.ServerCapabilities capabilities = McpSchema.ServerCapabilities.builder()
                .tools(true)
                .build();

        StatelessAsyncSpecification serverBuilder = McpServer.async(transport)
                .serverInfo(serverInfo)
                .capabilities(capabilities)
                .tools(groupTools)
                .requestTimeout(requestTimeout);

        if (StringUtils.hasText(groupConfig.getInstructions())) {
            serverBuilder.instructions(groupConfig.getInstructions());
        }

        return serverBuilder.build();
    }

    private static McpGroupProperties resolveGroupProperties(Environment environment, McpGroupProperties bound) {
        if (!bound.getGroups().isEmpty()) {
            log.info("[MCP] mcp.groups loaded from @ConfigurationProperties, groups={}", bound.getGroups().keySet());
            return bound;
        }
        log.warn("[MCP] @ConfigurationProperties mcp.groups is empty, fallback to Binder.bind(\"mcp\")");
        McpGroupProperties binderResult = Binder.get(environment)
                .bind("mcp", Bindable.of(McpGroupProperties.class))
                .orElse(bound);
        log.info("[MCP] Binder.bind(\"mcp\") groups={}", binderResult.getGroups().keySet());
        return binderResult;
    }

    private static Duration resolveRequestTimeout(
            McpGroupProperties groupProperties,
            McpGroupProperties.GroupConfig groupConfig) {
        if (groupConfig.getRequestTimeout() != null) {
            return groupConfig.getRequestTimeout();
        }
        return groupProperties.getRequestTimeout();
    }

    private static void validateGroupConfig(String groupKey, McpGroupProperties.GroupConfig groupConfig) {
        if (!StringUtils.hasText(groupConfig.getPath())) {
            throw new IllegalStateException("MCP group '" + groupKey + "' must define path");
        }
        if (!StringUtils.hasText(groupConfig.getServerName())) {
            throw new IllegalStateException("MCP group '" + groupKey + "' must define server-name");
        }
        if (groupConfig.getTools().isEmpty()) {
            throw new IllegalStateException("MCP group '" + groupKey + "' must declare at least one tool");
        }
    }

    private static String normalizePath(String path) {
        String normalized = path.trim();
        if (!normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }
        if (normalized.endsWith("/") && normalized.length() > 1) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    public record McpGroupServerRegistry(
            RouterFunction<?> routerFunction,
            List<McpStatelessAsyncServer> servers,
            List<WebFluxStatelessServerTransport> transports) {
    }
}