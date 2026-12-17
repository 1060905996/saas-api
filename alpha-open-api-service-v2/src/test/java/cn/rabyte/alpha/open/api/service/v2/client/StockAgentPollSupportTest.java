package cn.rabyte.alpha.open.api.service.v2.client;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockAgentPollSupportTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    @Test
    void shouldParseQuestionIdFromAddResponse() {
        String body = """
                {"code":200000,"message":"success","data":{"questionId":"q-123"}}
                """;
        String questionId = StockAgentPollSupport.parseQuestionId(body, "test-add", objectMapper);
        assertEquals("q-123", questionId);
    }

    @Test
    void shouldParseRunningStatusSnapshot() {
        String body = """
                {"code":200000,"data":{"questionId":"q-123","status":4}}
                """;
        StockAgentPollSupport.AgentPollSnapshot snapshot = StockAgentPollSupport.parseStatusSnapshot(
                body, "test-status", "q-123", objectMapper);
        assertEquals(4, snapshot.statusCode());
        assertFalse(snapshot.terminal());
    }

    @Test
    void shouldParseSuccessSnapshotWithAnswerAndReferences() throws Exception {
        String body = """
                {"code":200000,"data":{"questionId":"q-123","status":1,"answer":"结论","references":[{"title":"研报"}]}}
                """;
        StockAgentPollSupport.AgentPollSnapshot snapshot = StockAgentPollSupport.parseStatusSnapshot(
                body, "test-status", "q-123", objectMapper);
        assertTrue(snapshot.terminal());
        assertEquals("结论", snapshot.answer());
        String formatted = StockAgentPollSupport.formatAgentResult(
                "stock-one-page", snapshot, objectMapper.writerWithDefaultPrettyPrinter());
        assertTrue(formatted.contains("## 回答"));
        assertTrue(formatted.contains("结论"));
        assertTrue(formatted.contains("研报"));
    }
}
