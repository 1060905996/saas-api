package cn.rabyte.alpha.open.api.service.v2.support;

import org.slf4j.Logger;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

public final class McpLogHelper {

    public static final int MAX_LOG_LENGTH = 2048;

    public static final int SSE_EVENT_PREVIEW_LENGTH = 512;

    private McpLogHelper() {
    }

    public static String truncate(String value) {
        return truncate(value, MAX_LOG_LENGTH);
    }

    public static String truncate(String value, int maxLength) {
        if (value == null) {
            return "null";
        }
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength) + "...[TRUNCATED, total=" + value.length() + " chars]";
    }

    public static String describeThrowable(Throwable ex) {
        if (ex == null) {
            return "null";
        }
        StringBuilder builder = new StringBuilder();
        builder.append(ex.getClass().getName()).append(": ").append(ex.getMessage());
        Throwable cause = ex.getCause();
        if (cause != null && cause != ex) {
            builder.append(", cause=").append(cause.getClass().getName()).append(": ").append(cause.getMessage());
        }
        return builder.toString();
    }

    public static void logRequest(Logger log, String stage, String operation, String appAgent, String path, String body) {
        log.info("[{}] request-start operation={}, app-agent={}, path={}, body={}",
                stage, operation, appAgent, path, truncate(body));
    }

    public static void logSuccess(Logger log, String stage, String operation, String appAgent, long elapsedMs,
                                  String responseSummary) {
        log.info("[{}] request-success operation={}, app-agent={}, elapsedMs={}, response={}",
                stage, operation, appAgent, elapsedMs, truncate(responseSummary));
    }

    public static void logSseConnected(Logger log, String stage, String operation, String appAgent,
                                       int httpStatus, long elapsedMs, String contentType) {
        log.info("[{}] sse-connected operation={}, app-agent={}, httpStatus={}, contentType={}, elapsedMs={}",
                stage, operation, appAgent, httpStatus, contentType, elapsedMs);
    }

    public static void logSseFirstChunk(Logger log, String stage, String operation, String appAgent,
                                        long elapsedMs, int chunkBytes) {
        log.info("[{}] sse-first-chunk operation={}, app-agent={}, elapsedMs={}, chunkBytes={}",
                stage, operation, appAgent, elapsedMs, chunkBytes);
    }

    public static void logSseEvent(Logger log, String stage, String operation, String appAgent,
                                   long elapsedMs, int eventIndex, String preview) {
        log.info("[{}] sse-event operation={}, app-agent={}, eventIndex={}, elapsedMs={}, data={}",
                stage, operation, appAgent, eventIndex, elapsedMs, truncate(preview, SSE_EVENT_PREVIEW_LENGTH));
    }

    public static void logSseStreamComplete(Logger log, String stage, String operation, String appAgent,
                                            long elapsedMs, int eventCount, long totalBytes) {
        log.info("[{}] sse-complete operation={}, app-agent={}, eventCount={}, totalBytes={}, elapsedMs={}",
                stage, operation, appAgent, eventCount, totalBytes, elapsedMs);
    }

    public static void logJsonBodyFirstChunk(Logger log, String stage, String operation, String appAgent,
                                             int httpStatus, long firstChunkElapsedMs, int chunkBytes) {
        log.info("[{}] json-first-chunk operation={}, app-agent={}, httpStatus={}, firstChunkElapsedMs={}, chunkBytes={}",
                stage, operation, appAgent, httpStatus, firstChunkElapsedMs, chunkBytes);
    }

    public static void logJsonBodyComplete(Logger log, String stage, String operation, String appAgent,
                                           int httpStatus, long elapsedMs, long totalBytes, int chunkCount) {
        log.info("[{}] json-body-complete operation={}, app-agent={}, httpStatus={}, totalBytes={}, chunkCount={}, elapsedMs={}",
                stage, operation, appAgent, httpStatus, totalBytes, chunkCount, elapsedMs);
    }

    public static void logJsonBodyTooLarge(Logger log, String stage, String operation, String appAgent,
                                           String path, int maxBodyBytes, long actualBytes) {
        log.warn("[{}] json-body-too-large operation={}, app-agent={}, path={}, maxBytes={}, actualBytes={}",
                stage, operation, appAgent, path, maxBodyBytes, actualBytes);
    }

    public static void logFailure(Logger log, String stage, String operation, String appAgent, String path,
                                  String requestBody, Throwable ex) {
        if (ex instanceof WebClientResponseException responseException) {
            log.error("[{}] request-failed operation={}, app-agent={}, path={}, httpStatus={}, responseBody={}, requestBody={}",
                    stage,
                    operation,
                    appAgent,
                    path,
                    responseException.getStatusCode().value(),
                    truncate(responseException.getResponseBodyAsString()),
                    truncate(requestBody),
                    ex);
            return;
        }
        if (ex instanceof RestClientResponseException responseException) {
            log.error("[{}] request-failed operation={}, app-agent={}, path={}, httpStatus={}, responseBody={}, requestBody={}",
                    stage,
                    operation,
                    appAgent,
                    path,
                    responseException.getStatusCode().value(),
                    truncate(responseException.getResponseBodyAsString()),
                    truncate(requestBody),
                    ex);
            return;
        }
        log.error("[{}] request-failed operation={}, app-agent={}, path={}, requestBody={}, error={}",
                stage,
                operation,
                appAgent,
                path,
                truncate(requestBody),
                ex.getMessage(),
                ex);
    }
}
