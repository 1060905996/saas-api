package cn.rabyte.alpha.open.api.service.v2.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 收集并保留完整的 SSE 事件流，与后端 {@code data: {}\n\n} 格式对齐。
 * 支持 InputStream 一次性读取，也支持逐行流式追加（与测试模板 processSSEStream 一致）。
 */
final class SseEventCollector {

    private final List<SseEvent> events = new ArrayList<>();

    private SseEventBuilder current = new SseEventBuilder();

    String collectEvents(InputStream bodyStream) throws IOException {
        SseEventCollector collector = new SseEventCollector();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(bodyStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                collector.appendLine(line);
            }
        }
        return collector.finish();
    }

    void appendLine(String line) {
        if (line.isEmpty()) {
            current.build().ifPresent(events::add);
            current = new SseEventBuilder();
            return;
        }
        if (line.startsWith(":")) {
            current.comment = line;
            return;
        }
        if (line.startsWith("event:")) {
            current.eventType = line.substring(6).trim();
            return;
        }
        if (line.startsWith("id:")) {
            current.id = line.substring(3).trim();
            return;
        }
        if (line.startsWith("data:")) {
            current.dataLines.add(line.substring(5).trim());
        }
    }

    String finish() {
        current.build().ifPresent(events::add);
        if (events.isEmpty()) {
            throw new IllegalStateException("未从 SSE 响应中解析到任何事件");
        }
        return formatEvents(events);
    }

    int eventCount() {
        return events.size();
    }

    String eventPreview(int index) {
        return events.get(index).preview();
    }

    private static String formatEvents(List<SseEvent> events) {
        StringBuilder builder = new StringBuilder();
        builder.append("# SSE 完整事件流 (共 ").append(events.size()).append(" 个事件)\n\n");
        for (int i = 0; i < events.size(); i++) {
            builder.append("## event ").append(i + 1).append('\n');
            builder.append(events.get(i).render()).append("\n\n");
        }
        return builder.toString().trim();
    }

    private static final class SseEventBuilder {

        private final List<String> dataLines = new ArrayList<>();

        private String comment;

        private String eventType;

        private String id;

        java.util.Optional<SseEvent> build() {
            if (dataLines.isEmpty() && comment == null && eventType == null && id == null) {
                return java.util.Optional.empty();
            }
            return java.util.Optional.of(new SseEvent(
                    List.copyOf(dataLines),
                    comment,
                    eventType,
                    id
            ));
        }
    }

    private record SseEvent(List<String> dataLines, String comment, String eventType, String id) {

        String render() {
            StringBuilder builder = new StringBuilder();
            if (id != null && !id.isBlank()) {
                builder.append("id: ").append(id).append('\n');
            }
            if (eventType != null && !eventType.isBlank()) {
                builder.append("event: ").append(eventType).append('\n');
            }
            if (comment != null && !comment.isBlank()) {
                builder.append(comment).append('\n');
            }
            for (String dataLine : dataLines) {
                builder.append("data: ").append(dataLine).append('\n');
            }
            return builder.toString().stripTrailing();
        }

        String preview() {
            if (!dataLines.isEmpty()) {
                return String.join("", dataLines);
            }
            if (comment != null && !comment.isBlank()) {
                return comment;
            }
            if (eventType != null && !eventType.isBlank()) {
                return "event: " + eventType;
            }
            if (id != null && !id.isBlank()) {
                return "id: " + id;
            }
            return "(empty)";
        }
    }
}
