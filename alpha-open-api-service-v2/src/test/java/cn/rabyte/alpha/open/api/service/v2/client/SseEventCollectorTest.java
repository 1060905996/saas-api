package cn.rabyte.alpha.open.api.service.v2.client;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SseEventCollectorTest {

    private final SseEventCollector collector = new SseEventCollector();

    @Test
    void shouldPreserveAllSseEvents() throws Exception {
        String sse = """
                data: {"answer":"hello","answerOrder":1}

                data: {"answer":"hello world","answerOrder":2,"isEnd":true}

                """;
        String result = collector.collectEvents(toStream(sse));

        assertTrue(result.contains("共 2 个事件"));
        assertTrue(result.contains("data: {\"answer\":\"hello\",\"answerOrder\":1}"));
        assertTrue(result.contains("data: {\"answer\":\"hello world\",\"answerOrder\":2,\"isEnd\":true}"));
    }

    @Test
    void shouldPreserveHeartbeatComment() throws Exception {
        String sse = """
                : heartbeat

                data: {"answer":"ok"}

                """;
        String result = collector.collectEvents(toStream(sse));

        assertTrue(result.contains(": heartbeat"));
        assertTrue(result.contains("data: {\"answer\":\"ok\"}"));
    }

    @Test
    void shouldSupportIncrementalLineAppend() {
        SseEventCollector streamingCollector = new SseEventCollector();
        streamingCollector.appendLine("data: {\"answer\":\"hello\"}");
        streamingCollector.appendLine("");
        streamingCollector.appendLine("data: {\"answer\":\"done\",\"isEnd\":true}");
        streamingCollector.appendLine("");

        String result = streamingCollector.finish();

        assertTrue(result.contains("共 2 个事件"));
        assertTrue(result.contains("data: {\"answer\":\"done\",\"isEnd\":true}"));
    }

    private static ByteArrayInputStream toStream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}
