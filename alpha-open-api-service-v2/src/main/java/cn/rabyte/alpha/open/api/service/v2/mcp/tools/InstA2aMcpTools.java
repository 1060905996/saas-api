package cn.rabyte.alpha.open.api.service.v2.mcp.tools;

import cn.rabyte.alpha.open.api.service.v2.client.OpenApiClient;
import cn.rabyte.alpha.open.api.service.v2.security.McpRequestContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 机构版 PaiWork A2A MCP 工具（路径带 {@code -inst}，任务主键为 {@code questionId}）。
 */
@Service
public class InstA2aMcpTools {

    private static final Logger log = LoggerFactory.getLogger(InstA2aMcpTools.class);

    private static final int MAX_UPLOAD_BYTES = 40 * 1024 * 1024;

    private static final Set<String> A2A_SCOPES = Set.of("public", "user");

    private static final Set<String> A2A_SORTS = Set.of("invokeCount", "publishTime");

    private final OpenApiClient openApiClient;

    public InstA2aMcpTools(OpenApiClient openApiClient) {
        this.openApiClient = openApiClient;
    }

    @McpTool(
            name = "a2a-inst-skill-list",
            description = "机构版：查询 PaiWork 可用技能。scopes 必填：public、user，或两者逗号分隔。public 忽略名称和标签过滤；name/tags/labels/sortBy 只对 user 生效"
    )
    public Mono<String> a2aInstSkillList(
            @McpToolParam(description = "目录范围，必填：public、user，可逗号分隔", required = true) String scopes,
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页条数，默认 10", required = false) Integer pageSize,
            @McpToolParam(description = "名称包含匹配，仅 user 分块", required = false) String name,
            @McpToolParam(description = "排序：invokeCount（默认）或 publishTime，仅 user 分块", required = false) String sortBy,
            @McpToolParam(description = "标签精确匹配，逗号分隔，仅 user 分块", required = false) String tags,
            @McpToolParam(description = "场景分类编号，逗号分隔整数，仅 user 分块", required = false) String labels) {
        String resolvedScopes = normalizeScopeList(scopes);
        if (resolvedScopes == null) {
            return Mono.just("scopes 必填，只支持 public 和 user，且不能重复。");
        }
        String resolvedSort = SaasMcpTools.resolveEnum(sortBy, A2A_SORTS, "");
        if (resolvedSort == null) {
            return Mono.just("sortBy 只支持 invokeCount 或 publishTime。");
        }
        if (labels != null && !labels.isBlank() && !labels.matches("\\s*\\d+\\s*(,\\s*\\d+\\s*)*")) {
            return Mono.just("labels 必须是逗号分隔的整数。");
        }
        return executeTool("a2a-inst-skill-list", Map.of("scopes", resolvedScopes),
                () -> openApiClient.a2aInstSkillList(resolvedScopes, pageNum, pageSize, name, resolvedSort, tags, labels));
    }

    @McpTool(
            name = "a2a-inst-skill-enable",
            description = "机构版：开启或关闭 PaiWork 技能。写操作，调用前须已得到用户对技能和开/关动作的明确同意。enable：1 开启，0 关闭"
    )
    public Mono<String> a2aInstSkillEnable(
            @McpToolParam(description = "技能 ID，如 plaza_88", required = true) String skillId,
            @McpToolParam(description = "1 开启，0 关闭", required = true) Integer enable) {
        if (enable == null || (enable != 0 && enable != 1)) {
            return Mono.just("enable 只支持 1（开启）或 0（关闭）。");
        }
        if (skillId == null || skillId.isBlank()) {
            return Mono.just("skillId 不能为空。");
        }
        return executeTool("a2a-inst-skill-enable", Map.of("skillId", skillId, "enable", enable),
                () -> openApiClient.a2aInstSkillEnable(skillId, enable));
    }

    @McpTool(
            name = "a2a-inst-task-send",
            description = "机构版：提交 PaiWork 任务，异步受理并返回 questionId。检索、总结、问答优先用本工具。不传 modelLevel 时走平台默认 Ultra。不传 skillIds 时由后台自动路由"
    )
    public Mono<String> a2aInstTaskSend(
            @McpToolParam(description = "任务文本，必填，最多 100000 字", required = true) String text,
            @McpToolParam(description = "技能 ID，逗号分隔", required = false) String skillIds,
            @McpToolParam(description = "upload-input 返回的 fileId，逗号分隔，最多 10 个", required = false) String fileIds,
            @McpToolParam(description = "模型档位：1 Lite、3 Ultra、4 Frontier", required = false) Integer modelLevel,
            @McpToolParam(description = "任务模式：workAgent（默认）/ daAgent / docSearcher", required = false) String taskMode,
            @McpToolParam(description = "多轮会话 contextId", required = false) String contextId,
            @McpToolParam(description = "历史长度，0 到 100", required = false) Integer historyLength) {
        String error = SaasMcpTools.a2aSendError(text, fileIds, modelLevel, taskMode, null, contextId, null, historyLength);
        if (error != null) {
            return Mono.just(error);
        }
        return executeTool("a2a-inst-task-send", Map.of("text", text),
                () -> openApiClient.a2aInstTaskSend(text, contextId, skillIds, fileIds, modelLevel, taskMode, historyLength));
    }

    @McpTool(
            name = "a2a-inst-task-get",
            description = "机构版：按 questionId 查询 PaiWork 任务。终态为 COMPLETED、FAILED、CANCELED、REJECTED。建议间隔数秒再查；须使用提交时同一 app-agent"
    )
    public Mono<String> a2aInstTaskGet(
            @McpToolParam(description = "send-inst 返回的 questionId", required = true) String questionId,
            @McpToolParam(description = "历史长度，0 到 100", required = false) Integer historyLength) {
        if (questionId == null || questionId.isBlank()) {
            return Mono.just("questionId 不能为空。");
        }
        if (historyLength != null && (historyLength < 0 || historyLength > 100)) {
            return Mono.just("historyLength 必须在 0 到 100 之间。");
        }
        return executeTool("a2a-inst-task-get", Map.of("questionId", questionId),
                () -> openApiClient.a2aInstTaskGet(questionId, historyLength));
    }

    @McpTool(
            name = "a2a-inst-upload-input",
            description = "机构版：上传 PaiWork 任务输入文件，返回 fileId 供 send-inst 的 fileIds 使用。fileBase64 为文件内容 Base64，单文件≤40MB"
    )
    public Mono<String> a2aInstUploadInput(
            @McpToolParam(description = "文件名（含后缀），如 report.pdf", required = true) String fileName,
            @McpToolParam(description = "文件内容 Base64", required = true) String fileBase64,
            @McpToolParam(description = "工作区显示名，缺省为 fileName", required = false) String name) {
        if (fileName == null || fileName.isBlank()) {
            return Mono.just("fileName 不能为空。");
        }
        if (fileBase64 == null || fileBase64.isBlank()) {
            return Mono.just("fileBase64 不能为空。");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(fileBase64.replaceAll("\\s+", ""));
        } catch (IllegalArgumentException ex) {
            return Mono.just("fileBase64 不是合法的 Base64。");
        }
        if (bytes.length == 0) {
            return Mono.just("文件内容为空。");
        }
        if (bytes.length > MAX_UPLOAD_BYTES) {
            return Mono.just("单文件不能超过 40MB。");
        }
        String resolvedName = (name == null || name.isBlank()) ? fileName.trim() : name.trim();
        return executeTool("a2a-inst-upload-input", Map.of("fileName", fileName),
                () -> openApiClient.a2aInstUploadInputFile(bytes, fileName.trim(), resolvedName));
    }

    @McpTool(
            name = "a2a-inst-download-file",
            description = "机构版：下载任务产物。须传 get-inst 终态 files[].fileId 与对应 questionId。成功返回 Base64，非上传输入文件的 fileId"
    )
    public Mono<String> a2aInstDownloadFile(
            @McpToolParam(description = "send-inst 返回的 questionId", required = true) String questionId,
            @McpToolParam(description = "终态产物 fileId", required = true) String fileId) {
        if (questionId == null || questionId.isBlank()) {
            return Mono.just("questionId 不能为空。");
        }
        if (fileId == null || fileId.isBlank()) {
            return Mono.just("fileId 不能为空。");
        }
        return executeTool("a2a-inst-download-file", Map.of("questionId", questionId, "fileId", fileId),
                () -> openApiClient.a2aInstDownloadFile(questionId, fileId));
    }

    private static String normalizeScopeList(String scopes) {
        if (scopes == null || scopes.isBlank()) {
            return null;
        }
        java.util.List<String> items = new java.util.ArrayList<>();
        for (String part : scopes.split(",")) {
            String resolved = SaasMcpTools.resolveEnum(part, A2A_SCOPES, null);
            if (resolved == null || items.contains(resolved)) {
                return null;
            }
            items.add(resolved);
        }
        return String.join(",", items);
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