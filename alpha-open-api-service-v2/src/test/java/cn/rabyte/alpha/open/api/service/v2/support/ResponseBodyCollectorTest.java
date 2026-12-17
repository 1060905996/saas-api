package cn.rabyte.alpha.open.api.service.v2.support;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import reactor.core.publisher.Flux;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResponseBodyCollectorTest {

    private static final DefaultDataBufferFactory BUFFER_FACTORY = new DefaultDataBufferFactory();

    @Test
    void collectUtf8_joinsChunksAcrossUtf8Boundary() {
        String payload = "种业转基因商业化进展";
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        DataBuffer first = BUFFER_FACTORY.wrap(ByteBuffer.wrap(bytes, 0, 4));
        DataBuffer second = BUFFER_FACTORY.wrap(ByteBuffer.wrap(bytes, 4, bytes.length - 4));

        ResponseBodyCollector.CollectResult result = ResponseBodyCollector
                .collectUtf8(Flux.just(first, second), 1024, System.currentTimeMillis())
                .block();

        assertEquals(payload, result.body());
        assertEquals(bytes.length, result.totalBytes());
        assertEquals(2, result.chunkCount());
    }

    @Test
    void collectUtf8_rejectsWhenExceedingLimit() {
        DataBuffer buffer = BUFFER_FACTORY.wrap("0123456789".getBytes(StandardCharsets.UTF_8));

        ResponseBodyTooLargeException ex = assertThrows(ResponseBodyTooLargeException.class,
                () -> ResponseBodyCollector.collectUtf8(Flux.just(buffer), 5, System.currentTimeMillis()).block());
        assertEquals(5, ex.getMaxBodyBytes());
        assertTrue(ex.getActualBytes() > 5);
    }

    @Test
    void collectUtf8_allowsExactLimit() {
        byte[] bytes = "12345".getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = BUFFER_FACTORY.wrap(bytes);

        ResponseBodyCollector.CollectResult result = ResponseBodyCollector
                .collectUtf8(Flux.just(buffer), 5, System.currentTimeMillis())
                .block();

        assertEquals("12345", result.body());
        assertEquals(5, result.totalBytes());
    }

    @Test
    void collectUtf8_returnsEmptyBodyWhenNoChunks() {
        ResponseBodyCollector.CollectResult result = ResponseBodyCollector
                .collectUtf8(Flux.empty(), 1024, System.currentTimeMillis())
                .block();

        assertEquals("", result.body());
        assertEquals(0, result.totalBytes());
        assertEquals(0, result.chunkCount());
    }
}
