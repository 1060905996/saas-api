package cn.rabyte.alpha.open.api.service.v2.client;

import cn.rabyte.alpha.open.api.service.v2.mcp.tools.PaiPaiMcpTools;
import org.junit.jupiter.api.Test;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaiPaiMcpToolsTest {

    private static final Set<String> EXPECTED_TOOLS = Set.of(
            "hello",
            "qa-text",
            "recall-knowledge",
            "stock-report",
            "watchlist",
            "sw-industry-list",
            "search-image-chart",
            "da-query-inst",
            "doc-search-inst",
            "agent-performance-comment",
            "stock-one-page",
            "stock-survey-outline",
            "theme-stock-pick",
            "stock-investment-logic",
            "comparable-companies",
            "view-challenge",
            "industry-one-pager",
            "stock-fund-select",
            "theme-fund-select",
            "research-chart-draw"
    );

    @Test
    void shouldExposeAllAlphapaiResearchTools() {
        Set<String> toolNames = Arrays.stream(PaiPaiMcpTools.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(McpTool.class))
                .map(method -> {
                    McpTool annotation = method.getAnnotation(McpTool.class);
                    return annotation.name().isBlank() ? method.getName() : annotation.name();
                })
                .collect(Collectors.toSet());

        assertEquals(EXPECTED_TOOLS.size(), toolNames.size());
        assertTrue(toolNames.containsAll(EXPECTED_TOOLS));
    }

    @Test
    void shouldDescribeAllToolParameters() throws NoSuchMethodException {
        Method qaText = PaiPaiMcpTools.class.getDeclaredMethod(
                "qaText", String.class, java.util.List.class, String.class,
                Boolean.class, Boolean.class, String.class, String.class);

        for (Parameter parameter : qaText.getParameters()) {
            McpToolParam annotation = parameter.getAnnotation(McpToolParam.class);
            assertTrue(annotation != null, "参数缺少 @McpToolParam: " + parameter.getName());
            assertFalse(annotation.description().isBlank(), "参数描述不能为空: " + parameter.getName());
        }
    }
}
