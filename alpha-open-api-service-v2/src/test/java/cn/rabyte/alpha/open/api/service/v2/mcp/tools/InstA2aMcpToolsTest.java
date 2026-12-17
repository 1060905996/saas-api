package cn.rabyte.alpha.open.api.service.v2.mcp.tools;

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

class InstA2aMcpToolsTest {

    private static final Set<String> EXPECTED_TOOLS = Set.of(
            "a2a-inst-skill-list",
            "a2a-inst-skill-enable",
            "a2a-inst-task-send",
            "a2a-inst-task-get",
            "a2a-inst-upload-input",
            "a2a-inst-download-file"
    );

    @Test
    void shouldExposeInstA2aTools() {
        Set<String> toolNames = Arrays.stream(InstA2aMcpTools.class.getDeclaredMethods())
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
    void shouldDescribeAllToolParameters() {
        for (Method method : InstA2aMcpTools.class.getDeclaredMethods()) {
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
}