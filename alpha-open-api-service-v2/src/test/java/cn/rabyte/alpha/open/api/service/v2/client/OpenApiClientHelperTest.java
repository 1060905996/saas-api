package cn.rabyte.alpha.open.api.service.v2.client;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenApiClientHelperTest {

    @Test
    void shouldEncodePdfBytesAsBase64() {
        byte[] pdf = "%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII);
        assertTrue(OpenApiClient.isPdf(pdf));
        assertFalse(OpenApiClient.isPdf("{\"code\":200000}".getBytes(StandardCharsets.UTF_8)));

        String formatted = OpenApiClient.formatBinaryPdf(pdf);
        assertTrue(formatted.contains("bytes: " + pdf.length));
        assertTrue(formatted.contains("encoding: base64"));
        assertTrue(formatted.contains(Base64.getEncoder().encodeToString(pdf)));
    }

    @Test
    void shouldNormalizeMeetingTime() {
        assertEquals(null, OpenApiClient.normalizeMeetingTime(null, false));
        assertEquals("2026-01-01 00:00:00", OpenApiClient.normalizeMeetingTime("2026-01-01", false));
        assertEquals("2026-01-01 23:59:59", OpenApiClient.normalizeMeetingTime("2026-01-01", true));
        assertEquals("2026-01-01 12:00:00", OpenApiClient.normalizeMeetingTime("2026-01-01 12:00:00", false));
    }

    @Test
    void shouldSplitCommaSeparatedValues() {
        assertEquals(List.of(), OpenApiClient.splitCommaSeparated(null));
        assertEquals(List.of(), OpenApiClient.splitCommaSeparated("  "));
        assertEquals(List.of("600519.SH", "000001.SZ"), OpenApiClient.splitCommaSeparated("600519.SH, 000001.SZ"));
    }

    @Test
    void shouldAppendEncodedQueryParams() {
        assertEquals("/open-api/v1/points/inst/log/list",
                OpenApiClient.appendQuery("/open-api/v1/points/inst/log/list", Map.of()));

        Map<String, Object> query = new LinkedHashMap<>();
        query.put("updateTime", "2026-08-10 15:30:01");
        query.put("lastId", 12345L);
        query.put("blank", "  ");
        query.put("nil", null);

        String uri = OpenApiClient.appendQuery("/open-api/v1/points/inst/log/list", query);
        assertTrue(uri.startsWith("/open-api/v1/points/inst/log/list?"));
        assertTrue(uri.contains("updateTime=2026-08-10%2015:30:01"));
        assertTrue(uri.contains("lastId=12345"));
        assertTrue(!uri.contains("blank="));
        assertTrue(!uri.contains("nil="));
    }
}
