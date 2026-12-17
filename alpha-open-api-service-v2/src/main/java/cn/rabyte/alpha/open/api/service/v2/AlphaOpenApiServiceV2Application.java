package cn.rabyte.alpha.open.api.service.v2;

import org.springframework.ai.mcp.server.common.autoconfigure.McpServerAutoConfiguration;
import org.springframework.ai.mcp.server.common.autoconfigure.McpServerStatelessAutoConfiguration;
import org.springframework.ai.mcp.server.webflux.autoconfigure.McpServerStatelessWebFluxAutoConfiguration;
import org.springframework.ai.mcp.server.webflux.autoconfigure.McpServerStreamableHttpWebFluxAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication(exclude = {
        McpServerAutoConfiguration.class,
        McpServerStatelessAutoConfiguration.class,
        McpServerStreamableHttpWebFluxAutoConfiguration.class,
        McpServerStatelessWebFluxAutoConfiguration.class
})
@EnableDiscoveryClient
public class AlphaOpenApiServiceV2Application {

    public static void main(String[] args) {
        SpringApplication.run(AlphaOpenApiServiceV2Application.class, args);
    }
}
