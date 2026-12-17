package cn.rabyte.alpha.open.api.service.v2.support;

import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 以 {@link DataBuffer} 流式拼接响应体，绕过 WebClient codec 的 maxInMemorySize 限制。
 */
public final class ResponseBodyCollector {

    private static final int INITIAL_BUFFER_SIZE = 8192;

    private ResponseBodyCollector() {
    }

    public record CollectResult(String body, long totalBytes, int chunkCount,
                                long firstChunkElapsedMs, int firstChunkBytes) {
    }

    public record BytesResult(byte[] body, long totalBytes, int chunkCount,
                              long firstChunkElapsedMs, int firstChunkBytes) {
    }

    public static Mono<CollectResult> collectUtf8(Flux<DataBuffer> bodyFlux, int maxBodyBytes, long startMs) {
        return collectBytes(bodyFlux, maxBodyBytes, startMs)
                .map(result -> new CollectResult(
                        new String(result.body(), StandardCharsets.UTF_8),
                        result.totalBytes(),
                        result.chunkCount(),
                        result.firstChunkElapsedMs(),
                        result.firstChunkBytes()));
    }

    public static Mono<BytesResult> collectBytes(Flux<DataBuffer> bodyFlux, int maxBodyBytes, long startMs) {
        AtomicLong totalBytes = new AtomicLong(0);
        AtomicInteger chunkCount = new AtomicInteger(0);
        AtomicLong firstChunkElapsedMs = new AtomicLong(-1);
        AtomicInteger firstChunkBytes = new AtomicInteger(0);

        return bodyFlux
                .concatMap(buffer -> {
                    int readable = buffer.readableByteCount();
                    if (firstChunkElapsedMs.get() < 0) {
                        firstChunkElapsedMs.set(Math.max(System.currentTimeMillis() - startMs, 0));
                        firstChunkBytes.set(readable);
                    }
                    if (totalBytes.addAndGet(readable) > maxBodyBytes) {
                        DataBufferUtils.release(buffer);
                        return Mono.<DataBuffer>error(
                                new ResponseBodyTooLargeException(maxBodyBytes, totalBytes.get()));
                    }
                    chunkCount.incrementAndGet();
                    return Mono.just(buffer);
                })
                .reduce(new ByteArrayOutputStream(INITIAL_BUFFER_SIZE), ResponseBodyCollector::appendBuffer)
                .defaultIfEmpty(new ByteArrayOutputStream(0))
                .map(out -> new BytesResult(
                        out.toByteArray(),
                        totalBytes.get(),
                        chunkCount.get(),
                        Math.max(firstChunkElapsedMs.get(), 0),
                        firstChunkBytes.get()));
    }

    private static ByteArrayOutputStream appendBuffer(ByteArrayOutputStream out, DataBuffer buffer) {
        try (InputStream inputStream = buffer.asInputStream(true)) {
            inputStream.transferTo(out);
        } catch (IOException ex) {
            DataBufferUtils.release(buffer);
            throw new IllegalStateException("读取 Open API 响应体失败", ex);
        }
        return out;
    }
}
