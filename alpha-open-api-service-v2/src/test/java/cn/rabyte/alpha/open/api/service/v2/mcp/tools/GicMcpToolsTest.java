package cn.rabyte.alpha.open.api.service.v2.mcp.tools;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GicMcpToolsTest {

    @Test
    void shouldUseAllGicTypesWhenTypeIsBlank() {
        String resolved = GicMcpTools.resolveGicRecallType(null);
        assertTrue(GicMcpTools.GIC_RECALL_TYPES.stream().allMatch(resolved::contains));

        resolved = GicMcpTools.resolveGicRecallType("  ");
        assertTrue(GicMcpTools.GIC_RECALL_TYPES.stream().allMatch(resolved::contains));
    }

    @Test
    void shouldAcceptValidGicTypes() {
        assertEquals("report,ann", GicMcpTools.resolveGicRecallType("report, ann"));
    }

    @Test
    void shouldRejectNonGicTypes() {
        assertNull(GicMcpTools.resolveGicRecallType("foreign_report"));
        assertNull(GicMcpTools.resolveGicRecallType("roadShow_us,report"));
    }

    @Test
    void shouldDeduplicateValidTypes() {
        assertEquals("report", GicMcpTools.resolveGicRecallType("report,report"));
    }
}
