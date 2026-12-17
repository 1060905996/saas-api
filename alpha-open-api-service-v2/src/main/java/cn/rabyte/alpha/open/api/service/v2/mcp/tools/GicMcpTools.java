package cn.rabyte.alpha.open.api.service.v2.mcp.tools;

import cn.rabyte.alpha.open.api.service.v2.client.OpenApiClient;
import cn.rabyte.alpha.open.api.service.v2.security.McpRequestContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * GIC 客户专用 MCP 工具：recall 类型范围与标准版不同。
 */
@Service
public class GicMcpTools {

    private static final Logger log = LoggerFactory.getLogger(GicMcpTools.class);

    static final Set<String> GIC_RECALL_TYPES = Set.of(
            "roadShow",
            "roadShow_ir",
            "report",
            "third_report",
            "ann",
            "comment",
            "vps",
            "social_media",
            "edb");

    private static final String GIC_RECALL_TYPE_DESC =
            "数据类型，逗号分隔（不传则召回以下全部类型）。可选值："
                    + "roadShow(内资纪要)、roadShow_ir(上市公司官方路演纪要)、"
                    + "report(内资研报)、third_report(三方研报)、ann(公告库)、"
                    + "comment(券商点评)、vps(基金定期报告)、social_media(社媒)、edb(指标库)";

    private final OpenApiClient openApiClient;

    public GicMcpTools(OpenApiClient openApiClient) {
        this.openApiClient = openApiClient;
    }

    @McpTool(
            name = "recall-knowledge-gic",
            description = "投研知识检索（基于RAG）：获取会被送入大模型的原始底层数据，适合自行加工或构建自定义 RAG 流程"
    )
    public Mono<String> recall(
            @McpToolParam(description = "查询问题", required = true) String query,
            @McpToolParam(description = GIC_RECALL_TYPE_DESC, required = false) String type,
            @McpToolParam(description = "是否返回截断前完整内容。true=完整内容；false=截断内容（与送入大模型一致，默认）", required = false) Boolean noCutoff,
            @McpToolParam(description = "数据筛选开始日期，格式：YYYY-MM-DD", required = false) String startTime,
            @McpToolParam(description = "数据筛选结束日期，格式：YYYY-MM-DD", required = false) String endTime) {
        String resolvedType = resolveGicRecallType(type);
        if (resolvedType == null) {
            return Mono.just("无效的 type 参数，GIC 仅支持：" + String.join(", ", GIC_RECALL_TYPES));
        }

        Map<String, Object> params = new LinkedHashMap<>();
        params.put("query", query);
        params.put("type", resolvedType);
        params.put("noCutoff", noCutoff);
        params.put("startTime", startTime);
        params.put("endTime", endTime);
        return executeTool("recall-knowledge-gic", params,
                () -> openApiClient.recallKnowledge(query, resolvedType, noCutoff, startTime, endTime));
    }

    static String resolveGicRecallType(String type) {
        if (type == null || type.isBlank()) {
            return String.join(",", GIC_RECALL_TYPES);
        }
        List<String> invalidTypes = new ArrayList<>();
        List<String> validTypes = new ArrayList<>();
        for (String part : type.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (GIC_RECALL_TYPES.contains(trimmed)) {
                validTypes.add(trimmed);
            } else {
                invalidTypes.add(trimmed);
            }
        }
        if (!invalidTypes.isEmpty()) {
            return null;
        }
        if (validTypes.isEmpty()) {
            return String.join(",", GIC_RECALL_TYPES);
        }
        return validTypes.stream().distinct().collect(Collectors.joining(","));
    }

    private Mono<String> executeTool(String toolName, Map<String, Object> params, Supplier<Mono<String>> action) {
        return McpRequestContext.getAppAgent()
                .flatMap(appAgent -> {
                    long startMs = System.currentTimeMillis();
                    log.info("[MCP Tool] 开始调用 tool={}, app-agent={}, params={}", toolName, appAgent, params);
                    return action.get()
                            .switchIfEmpty(Mono.just("工具调用完成，但未返回任何内容。"))
                            .map(result -> result == null || result.isBlank()
                                    ? "工具调用完成，但返回内容为空。"
                                    : result)
                            .doOnSuccess(result -> log.info(
                                    "[MCP Tool] 调用成功 tool={}, app-agent={}, elapsedMs={}, resultLength={}",
                                    toolName, appAgent, System.currentTimeMillis() - startMs,
                                    result == null ? 0 : result.length()))
                            .doOnError(ex -> log.error(
                                    "[MCP Tool] 调用失败 tool={}, app-agent={}, params={}, elapsedMs={}, error={}",
                                    toolName, appAgent, params, System.currentTimeMillis() - startMs, ex.getMessage(), ex));
                });
    }
}
