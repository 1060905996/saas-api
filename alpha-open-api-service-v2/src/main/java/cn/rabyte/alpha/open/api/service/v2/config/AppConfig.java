package cn.rabyte.alpha.open.api.service.v2.config;

import cn.rabyte.alpha.open.api.service.v2.config.OpenApiProperties.HttpPool;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.reactor.netty.NettyServerCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;
import reactor.netty.resources.LoopResources;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties({OpenApiProperties.class, McpServerNettyProperties.class})
public class AppConfig {

    @Bean
    WebClient openApiWebClient(OpenApiProperties properties) {
        HttpPool pool = properties.getHttpPool();
        ConnectionProvider connectionProvider = ConnectionProvider.builder("open-api")
                .maxConnections(pool.getMaxConnections())
                .pendingAcquireMaxCount(pool.getPendingAcquireMaxCount())
                .maxIdleTime(Duration.ofSeconds(pool.getMaxIdleTimeSeconds()))
                .maxLifeTime(Duration.ofSeconds(pool.getMaxLifeTimeSeconds()))
                .evictInBackground(Duration.ofSeconds(pool.getEvictInBackgroundSeconds()))
                .build();

        HttpClient httpClient = HttpClient.create(connectionProvider)
                .responseTimeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()))
                .option(io.netty.channel.ChannelOption.CONNECT_TIMEOUT_MILLIS,
                        properties.getConnectTimeoutSeconds() * 1000);

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .baseUrl(trimTrailingSlash(properties.getBaseUrl()))
                .build();
    }

    @Bean
    NettyServerCustomizer mcpNettyServerCustomizer(McpServerNettyProperties nettyProperties) {
        return server -> {
            reactor.netty.http.server.HttpServer configured = server;
            if (nettyProperties.getWorkerCount() > 0) {
                int selectCount = nettyProperties.getIoSelectCount() > 0
                        ? nettyProperties.getIoSelectCount()
                        : 1;
                LoopResources loopResources = LoopResources.create(
                        "mcp-server", selectCount, nettyProperties.getWorkerCount(), true);
                configured = configured.runOn(loopResources);
            }
            return configured
                    .option(io.netty.channel.ChannelOption.CONNECT_TIMEOUT_MILLIS,
                            nettyProperties.getConnectionTimeoutSeconds() * 1000)
                    .idleTimeout(Duration.ofSeconds(nettyProperties.getIdleTimeoutSeconds()));
        };
    }

    private static String trimTrailingSlash(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return "";
        }
        return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }
}
