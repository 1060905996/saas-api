package cn.rabyte.alpha.open.api.service.v2.client;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstAsyncTaskPollSupportTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldParseTaskIdAndDetectReportTerminal() {
        String submit = """
                {"code":200000,"message":"success","data":{"taskId":"T001","status":"running","error":null}}
                """;
        assertEquals("T001", InstAsyncTaskPollSupport.parseTaskId(submit, "test", objectMapper));

        String running = """
                {"code":200000,"data":{"taskId":"T001","status":"running","success":false}}
                """;
        assertFalse(InstAsyncTaskPollSupport.isReportTerminal(running, "test", objectMapper));

        String done = """
                {"code":200000,"data":{"taskId":"T001","status":"succeeded","success":true,"answer":"# ok"}}
                """;
        assertTrue(InstAsyncTaskPollSupport.isReportTerminal(done, "test", objectMapper));
    }

    @Test
    void shouldDetectSlidesTerminal() {
        String running = """
                {"code":200000,"data":{"taskId":"S001","status":"RUNNING","phase":"generating"}}
                """;
        assertFalse(InstAsyncTaskPollSupport.isSlidesTerminal(running, "test", objectMapper));

        String success = """
                {"code":200000,"data":{"taskId":"S001","status":"SUCCESS","result":{"pptxUrl":"https://example/p.pptx"}}}
                """;
        assertTrue(InstAsyncTaskPollSupport.isSlidesTerminal(success, "test", objectMapper));
    }
}
