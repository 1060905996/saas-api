package cn.rabyte.alpha.open.api.service.v2.mcp.tools;

import cn.rabyte.alpha.open.api.service.v2.client.SaasOpenApiClient;
import org.junit.jupiter.api.Test;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaasMcpToolsTest {

    @Test
    void shouldDescribeAllToolParameters() {
        for (Method method : SaasMcpTools.class.getDeclaredMethods()) {
            if (!method.isAnnotationPresent(McpTool.class)) {
                continue;
            }
            for (Parameter parameter : method.getParameters()) {
                McpToolParam annotation = parameter.getAnnotation(McpToolParam.class);
                assertTrue(annotation != null, "参数缺少 @McpToolParam: " + method.getName() + "#" + parameter.getName());
                assertFalse(annotation.description().isBlank(),
                        "参数描述不能为空: " + method.getName() + "#" + parameter.getName());
            }
        }
    }

    @Test
    void saasConfigShouldOnlyReferenceExistingTools() throws IOException {
        Set<String> available = new HashSet<>();
        available.addAll(toolNames(SaasMcpTools.class));
        available.addAll(toolNames(PaiPaiMcpTools.class));
        available.addAll(toolNames(InstMcpTools.class));
        available.addAll(toolNames(GicMcpTools.class));

        Set<String> configured = Files.readAllLines(Path.of(
                        "src/main/resources/rabyte/alpha-open-api-service-v2-saas-dev.yml"))
                .stream()
                .map(String::trim)
                .filter(line -> line.startsWith("- "))
                .map(line -> line.substring(2).trim())
                .collect(Collectors.toSet());

        assertFalse(configured.isEmpty());
        assertTrue(available.containsAll(configured), "配置中存在未实现的工具: " + missing(configured, available));
    }

    @Test
    void shouldResolveSaasEnums() {
        assertEquals("foreign", SaasMcpTools.resolveEnum(" Foreign ", Set.of("domestic", "foreign", "independent"), null));
        assertNull(SaasMcpTools.resolveEnum("global", Set.of("domestic", "foreign"), null));
        assertEquals("markdown", SaasMcpTools.resolveEnum(" ", Set.of("markdown", "json"), "markdown"));

        assertEquals("A", SaasMcpTools.resolveMeetingMarket("a"));
        assertEquals("HK", SaasMcpTools.resolveMeetingMarket(" hk "));
        assertNull(SaasMcpTools.resolveMeetingMarket("HK,US"));
        assertNull(SaasMcpTools.resolveMeetingMarket(null));

        assertEquals("public,user", SaasMcpTools.normalizeScopeList("Public, USER"));
        assertNull(SaasMcpTools.normalizeScopeList("public,public"));
        assertNull(SaasMcpTools.normalizeScopeList("org"));

        assertTrue(SaasMcpTools.confirmed(" YES "));
        assertFalse(SaasMcpTools.confirmed("no"));
        assertNull(SaasMcpTools.a2aSendError("查询茅台", null, null, "workAgent", null, null, null, null));
        assertEquals("text 最多 100000 个字符。",
                SaasMcpTools.a2aSendError("a".repeat(100001), null, null, null, null, null, null, null));
        assertEquals("modelLevel 只支持 1、3 或 4。",
                SaasMcpTools.a2aSendError("问题", null, 2, null, null, null, null, null));
    }

    @Test
    void shouldMaskSaasPointsPii() {
        assertEquals("138****0000", SaasOpenApiClient.maskValue("mobile", "13812340000"));
        assertEquals("z****@x.com", SaasOpenApiClient.maskValue("email", "zhangsan@x.com"));
        assertEquals("张*", SaasOpenApiClient.maskValue("name", "张三"));
    }

    private static Set<String> toolNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(McpTool.class))
                .map(method -> method.getAnnotation(McpTool.class).name())
                .collect(Collectors.toSet());
    }

    private static Set<String> missing(Set<String> configured, Set<String> available) {
        Set<String> missing = new HashSet<>(configured);
        missing.removeAll(available);
        return missing;
    }
}
