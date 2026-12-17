package cn.rabyte.alpha.open.api.service.v2.mcp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 独立注册 MCP 分组配置，避免与 Spring AI MCP 扫描器的早期 Bean 初始化抢跑导致属性未绑定。
 */
@Configuration(proxyBeanMethods = false)
public class McpGroupPropertiesConfiguration {

    @Bean
    @ConfigurationProperties(prefix = "mcp")
    McpGroupProperties mcpGroupProperties() {
        return new McpGroupProperties();
    }
}
