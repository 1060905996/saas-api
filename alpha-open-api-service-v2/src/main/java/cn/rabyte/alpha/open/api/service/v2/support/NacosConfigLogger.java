package cn.rabyte.alpha.open.api.service.v2.support;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Environment;
import org.springframework.core.env.PropertySource;

import java.util.ArrayList;
import java.util.List;

/**
 * 启动期 Nacos / 配置加载诊断日志（不依赖 com.alibaba.cloud.nacos 的 DEBUG 开关）。
 */
public final class NacosConfigLogger {

    private static final Logger log = LoggerFactory.getLogger(NacosConfigLogger.class);

    private static final String[] MCP_PROBE_KEYS = {
            "mcp.default-group",
            "mcp.groups.gic.path",
            "mcp.groups.saas.path",
            "mcp.groups.inst.path",
            "mcp.groups.default.path",
            "paipai.open-api.base-url"
    };

    private NacosConfigLogger() {
    }

    public static void logDiagnostics(Environment environment, String stage) {
        log.info("[Nacos-Diag] stage={}, activeProfiles={}, applicationName={}",
                stage,
                String.join(",", environment.getActiveProfiles()),
                environment.getProperty("spring.application.name", "<unset>"));

        log.info("[Nacos-Diag] stage={}, configServer={}, configPrefix={}, configGroup={}, configNamespace={}, fileExtension={}",
                stage,
                environment.getProperty("spring.cloud.nacos.config.server-addr", "<unset>"),
                environment.getProperty("spring.cloud.nacos.config.prefix", "<unset>"),
                environment.getProperty("spring.cloud.nacos.config.group", "DEFAULT_GROUP"),
                environment.getProperty("spring.cloud.nacos.config.namespace", "<empty>"),
                environment.getProperty("spring.cloud.nacos.config.file-extension", "yml"));

        String expectedDataId = resolveExpectedDataId(environment);
        log.info("[Nacos-Diag] stage={}, expectedNacosDataId={}", stage, expectedDataId);

        String configImport = environment.getProperty("spring.config.import", "<unset>");
        log.info("[Nacos-Diag] stage={}, spring.config.import={}", stage, configImport);
        if (!configImport.toLowerCase().contains("nacos")) {
            log.error("[Nacos-Diag] stage={}, spring.config.import 缺少 nacos 入口；"
                    + " Spring Cloud Alibaba 2025.1+ 须配置 optional:nacos:${spring.application.name}.yml", stage);
        }

        logPropertySources(environment, stage);
        logMcpPropertyProbes(environment, stage);
    }

    private static String resolveExpectedDataId(Environment environment) {
        String prefix = environment.getProperty("spring.cloud.nacos.config.prefix");
        if (prefix == null || prefix.isBlank()) {
            prefix = environment.getProperty("spring.application.name", "");
        }
        String extension = environment.getProperty("spring.cloud.nacos.config.file-extension", "yml");
        if (prefix.isBlank()) {
            return "<unknown>";
        }
        return prefix + "." + extension;
    }

    private static void logPropertySources(Environment environment, String stage) {
        if (!(environment instanceof ConfigurableEnvironment configurableEnvironment)) {
            log.warn("[Nacos-Diag] stage={}, cannot inspect propertySources (not ConfigurableEnvironment)", stage);
            return;
        }

        List<String> nacosSources = new ArrayList<>();
        List<String> allSources = new ArrayList<>();
        for (PropertySource<?> propertySource : configurableEnvironment.getPropertySources()) {
            String name = propertySource.getName();
            allSources.add(name);
            if (name.toLowerCase().contains("nacos")) {
                nacosSources.add(name);
            }
        }

        log.info("[Nacos-Diag] stage={}, nacosPropertySources={}", stage, nacosSources.isEmpty() ? "[]" : nacosSources);
        log.info("[Nacos-Diag] stage={}, propertySourceCount={}, propertySourceNames={}",
                stage, allSources.size(), allSources);
    }

    private static void logMcpPropertyProbes(Environment environment, String stage) {
        for (String key : MCP_PROBE_KEYS) {
            boolean present = environment.containsProperty(key);
            String value = environment.getProperty(key);
            log.info("[Nacos-Diag] stage={}, probe key={}, present={}, value={}",
                    stage, key, present, present ? value : "<absent>");
        }
    }
}
