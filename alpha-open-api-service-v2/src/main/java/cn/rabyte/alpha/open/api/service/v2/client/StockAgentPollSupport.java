package cn.rabyte.alpha.open.api.service.v2.client;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectWriter;

/**
 * Agent 轮询（add + status）响应解析与 MCP 结果格式化。
 */
final class StockAgentPollSupport {

    static final int OPEN_API_SUCCESS_CODE = 200_000;

    /** @see cn.rabyte.alpha.open.api.common.entity.TaskDetailStatusEnum */
    static final int STATUS_FAILED = 0;

    static final int STATUS_SUCCESS = 1;

    static final int STATUS_RUNNING = 4;

    static final int STATUS_NOT_FOUND = 5;

    private StockAgentPollSupport() {
    }

    static String parseQuestionId(String responseBody, String operation, ObjectMapper objectMapper) {
        JsonNode root = readTree(responseBody, operation, objectMapper);
        ensureApiSuccess(root, operation);
        JsonNode data = root.get("data");
        if (data == null || data.isNull()) {
            throw new IllegalStateException("Open API 返回 data 为空: operation=" + operation);
        }
        String questionId = textOrNull(data.get("questionId"));
        if (questionId == null || questionId.isBlank()) {
            throw new IllegalStateException("Open API 返回 questionId 为空: operation=" + operation);
        }
        return questionId;
    }

    static AgentPollSnapshot parseStatusSnapshot(String responseBody,
                                                 String operation,
                                                 String questionId,
                                                 ObjectMapper objectMapper) {
        JsonNode root = readTree(responseBody, operation, objectMapper);
        ensureApiSuccess(root, operation);
        JsonNode data = root.get("data");
        if (data == null || data.isNull()) {
            throw new IllegalStateException("Open API status 返回 data 为空: operation=" + operation
                    + ", questionId=" + questionId);
        }
        int status = data.path("status").asInt(STATUS_RUNNING);
        String answer = textOrNull(data.get("answer"));
        JsonNode references = data.get("references");
        return new AgentPollSnapshot(questionId, status, answer, references);
    }

    static String formatAgentResult(String operation, AgentPollSnapshot snapshot, ObjectWriter prettyWriter)
            throws JacksonException {
        StringBuilder builder = new StringBuilder();
        builder.append("# ").append(operation).append(" 结果\n\n");
        builder.append("questionId: ").append(snapshot.questionId()).append('\n');
        builder.append("status: ").append(snapshot.statusCode())
                .append(" (").append(snapshot.statusLabel()).append(")\n\n");
        if (snapshot.answer() != null && !snapshot.answer().isBlank()) {
            builder.append("## 回答\n\n").append(snapshot.answer().trim()).append("\n\n");
        }
        builder.append("## 引用来源\n\n");
        if (snapshot.references() != null && !snapshot.references().isNull()
                && !snapshot.references().isEmpty()) {
            builder.append(prettyWriter.writeValueAsString(snapshot.references()).trim());
        } else {
            builder.append("无引用来源");
        }
        return builder.toString().trim();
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

    record AgentPollSnapshot(String questionId, int statusCode, String answer, JsonNode references) {

        boolean terminal() {
            return statusCode == STATUS_SUCCESS
                    || statusCode == STATUS_FAILED
                    || statusCode == STATUS_NOT_FOUND;
        }

        String statusLabel() {
            return switch (statusCode) {
                case STATUS_FAILED -> "超时失败";
                case STATUS_SUCCESS -> "成功";
                case STATUS_RUNNING -> "处理中";
                case STATUS_NOT_FOUND -> "问题不存在";
                default -> "未知(" + statusCode + ")";
            };
        }
    }
}
