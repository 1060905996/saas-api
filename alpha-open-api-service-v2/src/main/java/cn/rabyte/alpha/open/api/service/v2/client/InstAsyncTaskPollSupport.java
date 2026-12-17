package cn.rabyte.alpha.open.api.service.v2.client;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Locale;
import java.util.Set;

/**
 * DeepTask 写报告、Slides PPT 等异步任务的 Open API 响应解析。
 */
final class InstAsyncTaskPollSupport {

    static final int OPEN_API_SUCCESS_CODE = 200_000;

    private static final Set<String> REPORT_TERMINAL = Set.of("succeeded", "failed");

    private static final Set<String> SLIDES_TERMINAL = Set.of("SUCCESS", "FAILED");

    private InstAsyncTaskPollSupport() {
    }

    static String parseTaskId(String responseBody, String operation, ObjectMapper objectMapper) {
        JsonNode root = readTree(responseBody, operation, objectMapper);
        ensureApiSuccess(root, operation);
        JsonNode data = root.get("data");
        if (data == null || data.isNull()) {
            throw new IllegalStateException("Open API 返回 data 为空: operation=" + operation);
        }
        String error = textOrNull(data.get("error"));
        if (error != null) {
            throw new IllegalStateException("Open API 业务错误: operation=" + operation + ", error=" + error);
        }
        String taskId = textOrNull(data.get("taskId"));
        if (taskId == null || taskId.isBlank()) {
            throw new IllegalStateException("Open API 返回 taskId 为空: operation=" + operation);
        }
        return taskId;
    }

    static boolean isReportTerminal(String responseBody, String operation, ObjectMapper objectMapper) {
        JsonNode data = readStatusData(responseBody, operation, objectMapper);
        String status = textOrNull(data.get("status"));
        if (status == null) {
            return false;
        }
        return REPORT_TERMINAL.contains(status.toLowerCase(Locale.ROOT));
    }

    static boolean isSlidesTerminal(String responseBody, String operation, ObjectMapper objectMapper) {
        JsonNode data = readStatusData(responseBody, operation, objectMapper);
        String status = textOrNull(data.get("status"));
        if (status == null) {
            return false;
        }
        return SLIDES_TERMINAL.contains(status.toUpperCase(Locale.ROOT));
    }

    static String readStatusLabel(String responseBody, String operation, ObjectMapper objectMapper) {
        JsonNode data = readStatusData(responseBody, operation, objectMapper);
        return textOrNull(data.get("status"));
    }

    private static JsonNode readStatusData(String responseBody, String operation, ObjectMapper objectMapper) {
        JsonNode root = readTree(responseBody, operation, objectMapper);
        ensureApiSuccess(root, operation);
        JsonNode data = root.get("data");
        if (data == null || data.isNull()) {
            throw new IllegalStateException("Open API status 返回 data 为空: operation=" + operation);
        }
        return data;
    }

    private static JsonNode readTree(String responseBody, String operation, ObjectMapper objectMapper) {
        try {
            return objectMapper.readTree(responseBody);
        } catch (JacksonException ex) {
            throw new IllegalStateException("解析 Open API JSON 失败: operation=" + operation, ex);
        }
    }

    private static void ensureApiSuccess(JsonNode root, String operation) {
        int code = root.path("code").asInt(-1);
        if (code != OPEN_API_SUCCESS_CODE) {
            String message = root.path("message").asText("未知错误");
            throw new IllegalStateException("Open API 业务失败: operation=" + operation
                    + ", code=" + code + ", message=" + message);
        }
    }

    private static String textOrNull(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        String text = node.asText(null);
        return text == null || text.isBlank() ? null : text;
    }
}
