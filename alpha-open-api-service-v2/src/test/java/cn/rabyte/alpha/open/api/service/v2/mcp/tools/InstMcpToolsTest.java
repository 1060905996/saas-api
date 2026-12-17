package cn.rabyte.alpha.open.api.service.v2.mcp.tools;

import org.junit.jupiter.api.Test;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstMcpToolsTest {

    private static final Set<String> EXPECTED_TOOLS = Set.of(
            "announcement-list",
            "announcement-segment-list",
            "announcement-parsing-download",
            "announcement-pdf-download",
            "research-report-list",
            "research-report-detail",
            "research-report-pdf-download",
            "research-report-parsing-download",
            "industry-chain-theme-search",
            "industry-chain-theme-detail",
            "industry-chain-theme-quote",
            "industry-chain-theme-constituents",
            "industry-chain-stock-themes",
            "brokerage-commentary-list",
            "brokerage-commentary-detail",
            "brokerage-commentary-event-list",
            "bluebook-batch-list",
            "bluebook-topic-list",
            "bluebook-topic-detail",
            "points-log-list",
            "social-account-search",
            "social-article-list",
            "social-article-detail",
            "meeting-minutes-list",
            "meeting-minutes-detail",
            "research-calendar-list",
            "research-calendar-detail",
            "inst-hot-stock-board-list",
            "write-report-submit",
            "write-report-status",
            "slides-ppt-submit",
            "slides-ppt-status",
            "slides-ppt-generate"
    );

    @Test
    void shouldExposeInstitutionalSkillTools() {
        Set<String> toolNames = Arrays.stream(InstMcpTools.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(McpTool.class))
                .map(method -> {
                    McpTool annotation = method.getAnnotation(McpTool.class);
                    return annotation.name().isBlank() ? method.getName() : annotation.name();
                })
                .collect(Collectors.toSet());

        assertEquals(EXPECTED_TOOLS.size(), toolNames.size());
        assertTrue(toolNames.containsAll(EXPECTED_TOOLS));
    }

    @Test
    void shouldDescribeAllToolParameters() {
        for (Method method : InstMcpTools.class.getDeclaredMethods()) {
            if (!method.isAnnotationPresent(McpTool.class)) {
                continue;
            }
            for (Parameter parameter : method.getParameters()) {
                McpToolParam annotation = parameter.getAnnotation(McpToolParam.class);
                assertTrue(annotation != null, "参数缺少 @McpToolParam: " + method.getName() + "#" + parameter.getName());
                assertFalse(annotation.description().isBlank(),
                        "参数描述不能为空: " + method.getName() + "#" + parameter.getName());
            }
        }
    }

    @Test
    void shouldDefaultParsingDownloadTypeToMarkdown() {
        assertEquals("markdown", InstMcpTools.resolveParsingDownloadType(null));
        assertEquals("markdown", InstMcpTools.resolveParsingDownloadType("  "));
        assertEquals("json", InstMcpTools.resolveParsingDownloadType("JSON"));
        assertNull(InstMcpTools.resolveParsingDownloadType("zip"));
        assertNull(InstMcpTools.resolveParsingDownloadType("pdf"));
    }

    @Test
    void shouldResolveResearchReportFilters() {
        assertEquals("", InstMcpTools.resolveReportScope(null));
        assertEquals("domestic", InstMcpTools.resolveReportScope(" Domestic "));
        assertEquals("independent", InstMcpTools.resolveReportScope("independent"));
        assertNull(InstMcpTools.resolveReportScope("foreign"));

        assertEquals("", InstMcpTools.resolveReportPageCountRange(" "));
        assertEquals("between_10_30", InstMcpTools.resolveReportPageCountRange("BETWEEN_10_30"));
        assertNull(InstMcpTools.resolveReportPageCountRange("1-10"));

        assertEquals("deep,new_fortune", InstMcpTools.normalizeCsvEnum(" deep, NEW_FORTUNE ",
                java.util.Set.of("deep", "new_fortune")));
        assertNull(InstMcpTools.normalizeCsvEnum("deep,english", java.util.Set.of("deep", "new_fortune")));

        assertEquals("markdown", InstMcpTools.resolveReportParsingDownloadType(null));
        assertEquals("zip", InstMcpTools.resolveReportParsingDownloadType("ZIP"));
        assertNull(InstMcpTools.resolveReportParsingDownloadType("pdf"));
        assertEquals("organization", InstMcpTools.resolveReportParsingBy(null));
        assertEquals("user", InstMcpTools.resolveReportParsingBy(" USER "));
        assertNull(InstMcpTools.resolveReportParsingBy("inst"));

        assertNull(InstMcpTools.researchReportDetailError("report-id", null));
        assertNull(InstMcpTools.researchReportDetailError(null, "https://example/report"));
        assertNull(InstMcpTools.researchReportDetailError("report-id", "https://example/report"));
        assertEquals("reportId 与 webDetailLink 至少传一个。",
                InstMcpTools.researchReportDetailError("  ", null));
    }

    @Test
    void shouldResolveMeetingMarketType() {
        assertEquals("HK", InstMcpTools.resolveMeetingMarketType("hk"));
        assertEquals("US", InstMcpTools.resolveMeetingMarketType(" US "));
        assertNull(InstMcpTools.resolveMeetingMarketType(null));
        assertNull(InstMcpTools.resolveMeetingMarketType("A"));
        assertNull(InstMcpTools.resolveMeetingMarketType("HK,US"));
    }

    @Test
    void shouldResolveResearchCalendarEventType() {
        assertEquals("all", InstMcpTools.resolveResearchCalendarEventType(null, true));
        assertEquals("roadshow", InstMcpTools.resolveResearchCalendarEventType(" ROADSHOW ", true));
        assertEquals("strategy_meeting", InstMcpTools.resolveResearchCalendarEventType("strategy_meeting", false));
        assertNull(InstMcpTools.resolveResearchCalendarEventType(null, false));
        assertNull(InstMcpTools.resolveResearchCalendarEventType("all", false));
        assertNull(InstMcpTools.resolveResearchCalendarEventType("conference", true));
    }

    @Test
    void shouldRequireExactlyOneThemeIdentifier() {
        assertNull(InstMcpTools.exclusiveIdentifierError("HTHEM0001110", null, "themeHcode", "themeName"));
        assertNull(InstMcpTools.exclusiveIdentifierError(null, "人工智能", "themeHcode", "themeName"));
        assertEquals("themeHcode 与 themeName 必须二选一。",
                InstMcpTools.exclusiveIdentifierError("  ", null, "themeHcode", "themeName"));
        assertEquals("themeHcode 与 indexCode 只能传一个。",
                InstMcpTools.exclusiveIdentifierError("HTHEM0001110", "000001", "themeHcode", "indexCode"));
    }

    @Test
    void shouldRejectStarNumOutOfRange() {
        assertNull(InstMcpTools.starNumError(null));
        assertNull(InstMcpTools.starNumError(0));
        assertNull(InstMcpTools.starNumError(10));
        assertEquals("minStarNum 取值范围为 0 到 10。", InstMcpTools.starNumError(-1));
        assertEquals("minStarNum 取值范围为 0 到 10。", InstMcpTools.starNumError(11));
    }

    @Test
    void shouldRejectPartialPointsCursor() {
        assertFalse(InstMcpTools.hasOnlyOneCursor(null, null));
        assertFalse(InstMcpTools.hasOnlyOneCursor("  ", null));
        assertFalse(InstMcpTools.hasOnlyOneCursor("2026-08-10 15:30:01", 12345L));
        assertTrue(InstMcpTools.hasOnlyOneCursor("2026-08-10 15:30:01", null));
        assertTrue(InstMcpTools.hasOnlyOneCursor(null, 12345L));
    }

    @Test
    void shouldSplitSlideInstructionsByDoublePipe() {
        assertTrue(InstMcpTools.splitSlideInstructions(null).isEmpty());
        assertEquals(2, InstMcpTools.splitSlideInstructions("封面||结论").size());
        assertEquals("封面", InstMcpTools.splitSlideInstructions(" 封面 || 结论 ").get(0));
    }

    @Test
    void shouldValidateSlidesUrlExpireSeconds() {
        assertNull(InstMcpTools.urlExpireSecondsError(null));
        assertNull(InstMcpTools.urlExpireSecondsError(3600));
        assertEquals("urlExpireSeconds 必须在 60～604800 之间。", InstMcpTools.urlExpireSecondsError(59));
    }
}
