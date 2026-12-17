package cn.rabyte.alpha.open.api.service.v2.mcp.tools;

import cn.rabyte.alpha.open.api.service.v2.client.OpenApiClient;
import cn.rabyte.alpha.open.api.service.v2.security.McpRequestContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 机构版专用 MCP 工具：公告、机构研报、产业链题材、机构点评、蓝宝书、积分流水、社媒检索、港美股会议纪要、研究日程、
 * 机构热议榜单、DeepTask 写报告、Slides 写 PPT。PaiWork A2A 见 {@link InstA2aMcpTools}。
 */
@Service
public class InstMcpTools {

    private static final Logger log = LoggerFactory.getLogger(InstMcpTools.class);

    private static final Set<String> PARSING_DOWNLOAD_TYPES = Set.of("markdown", "json");

    private static final Set<String> REPORT_PARSING_DOWNLOAD_TYPES = Set.of("markdown", "json", "zip");

    private static final Set<String> REPORT_FEATURES = Set.of("deep", "new_fortune");

    private static final Set<String> REPORT_PAGE_COUNT_RANGES = Set.of("lt_10", "between_10_30", "gt_30");

    private static final Set<String> RESEARCH_CALENDAR_EVENT_TYPES = Set.of(
            "all", "roadshow", "investigation", "strategy_meeting", "industry_forum");

    private final OpenApiClient openApiClient;

    public InstMcpTools(OpenApiClient openApiClient) {
        this.openApiClient = openApiClient;
    }

    @McpTool(
            name = "announcement-list",
            description = "查询公告列表（机构版）。先获取实时 announcementId；该 ID 有时效性，不可复用旧示例"
    )
    public Mono<String> announcementList(
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页条数，默认 20，最大 100", required = false) Integer pageSize,
            @McpToolParam(description = "标题短语匹配", required = false) String keyword,
            @McpToolParam(description = "报告期起，格式：YYYY-MM-DD", required = false) String endDateFrom,
            @McpToolParam(description = "报告期止，格式：YYYY-MM-DD", required = false) String endDateTo,
            @McpToolParam(description = "发布日期起，格式：YYYY-MM-DD", required = false) String publishFrom,
            @McpToolParam(description = "发布日期止，格式：YYYY-MM-DD", required = false) String publishTo,
            @McpToolParam(description = "行业 code，逗号分隔（组内 OR）", required = false) String industryCode,
            @McpToolParam(description = "行业名称，逗号分隔（组内 OR）", required = false) String industryName,
            @McpToolParam(description = "股票代码，逗号分隔，如 600519.SH", required = false) String stockCode,
            @McpToolParam(description = "股票名称，逗号分隔", required = false) String stockName,
            @McpToolParam(description = "市场，逗号分隔：A / HK / US", required = false) String market,
            @McpToolParam(description = "公告类型 code，逗号分隔", required = false) String announcementTypeCode,
            @McpToolParam(description = "公告类型名称，逗号分隔", required = false) String announcementType,
            @McpToolParam(description = "排序字段：actual_publish_time / publish_time / end_date / score", required = false) String sortBy,
            @McpToolParam(description = "排序方向：asc / desc", required = false) String sortOrder) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pageNum", pageNum);
        params.put("pageSize", pageSize);
        params.put("keyword", keyword);
        params.put("endDateFrom", endDateFrom);
        params.put("endDateTo", endDateTo);
        params.put("publishFrom", publishFrom);
        params.put("publishTo", publishTo);
        params.put("industryCode", industryCode);
        params.put("industryName", industryName);
        params.put("stockCode", stockCode);
        params.put("stockName", stockName);
        params.put("market", market);
        params.put("announcementTypeCode", announcementTypeCode);
        params.put("announcementType", announcementType);
        params.put("sortBy", sortBy);
        params.put("sortOrder", sortOrder);
        return executeTool("announcement-list", params,
                () -> openApiClient.announcementList(
                        pageNum, pageSize, keyword, endDateFrom, endDateTo, publishFrom, publishTo,
                        industryCode, industryName, stockCode, stockName, market,
                        announcementTypeCode, announcementType, sortBy, sortOrder));
    }

    @McpTool(
            name = "announcement-segment-list",
            description = "查询公告全文分段（机构版）。announcementId 须来自最新 announcement-list"
    )
    public Mono<String> announcementSegmentList(
            @McpToolParam(description = "公告 ID（必填，来自 announcement-list）", required = true) String id,
            @McpToolParam(description = "在分段正文中搜索", required = false) String keyword,
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页分段数，默认 20，最大 100", required = false) Integer pageSize) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", id);
        params.put("keyword", keyword);
        params.put("pageNum", pageNum);
        params.put("pageSize", pageSize);
        return executeTool("announcement-segment-list", params,
                () -> openApiClient.announcementSegmentList(id, keyword, pageNum, pageSize));
    }

    @McpTool(
            name = "announcement-parsing-download",
            description = "下载公告深度解析文本（机构版）。默认 markdown，最适合 AI 阅读；仅支持 markdown/json，不返回 zip/pdf 二进制"
    )
    public Mono<String> announcementParsingDownload(
            @McpToolParam(description = "公告 ID（从 announcement-list 实时获取）", required = true) String id,
            @McpToolParam(description = "解析产物类型：markdown（默认）或 json", required = false) String downloadType) {
        String resolvedType = resolveParsingDownloadType(downloadType);
        if (resolvedType == null) {
            return Mono.just("MCP 仅支持 markdown 或 json 解析结果；zip/pdf 为二进制，请改用 markdown。");
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", id);
        params.put("downloadType", resolvedType);
        return executeTool("announcement-parsing-download", params,
                () -> openApiClient.announcementParsingDownload(id, resolvedType));
    }

    @McpTool(
            name = "announcement-pdf-download",
            description = "下载公告原始 PDF（机构版）。id 须来自最新 announcement-list，且 hasPdf 为真。成功时返回 Base64；阅读正文请优先使用 announcement-parsing-download"
    )
    public Mono<String> announcementPdfDownload(
            @McpToolParam(description = "公告 ID（从 announcement-list 实时获取）", required = true) String id) {
        Map<String, Object> params = Map.of("id", id);
        return executeTool("announcement-pdf-download", params,
                () -> openApiClient.announcementPdfDownload(id));
    }

    @McpTool(
            name = "research-report-list",
            description = "搜索机构研报列表。先获取实时 reportId；该 ID 有时效性，不可复用旧示例。reportScope 仅 domestic/independent，不传则服务端合并二者。枚举须用代码值"
    )
    public Mono<String> researchReportList(
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize,
            @McpToolParam(description = "研报范围：domestic=内资 / independent=独立；不传则服务端分别查询二者并合并", required = false) String reportScope,
            @McpToolParam(description = "关键词", required = false) String keyword,
            @McpToolParam(description = "研报日期起，格式：YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "研报日期止，格式：YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "研报类型，逗号分隔（组内 OR）：macro / strategy / industry / company / hk_research / us_research / fixed_income / exchange_rate / financial_engineering / esg / daily / stock_recommend / fund / new_stock / other", required = false) String reportType,
            @McpToolParam(description = "特征标签，逗号分隔：deep / new_fortune", required = false) String reportFeature,
            @McpToolParam(description = "行业 code，逗号分隔（组内 OR）", required = false) String industryCode,
            @McpToolParam(description = "行业名称，逗号分隔（组内 OR）", required = false) String industryName,
            @McpToolParam(description = "股票代码，逗号分隔（组内 OR），如 603380.SH", required = false) String stockCombSymbol,
            @McpToolParam(description = "股票名称，逗号分隔（组内 OR）", required = false) String stockName,
            @McpToolParam(description = "发布机构 code，逗号分隔。这是筛选条件，不是调用方身份", required = false) String institutionCode,
            @McpToolParam(description = "发布机构名称，逗号分隔", required = false) String institutionName,
            @McpToolParam(description = "国家或地区，逗号分隔：china / hong_kong / taiwan / united_states / global / japan / korea / india / singapore / germany / united_kingdom / france / canada / asia / europe / middle_east / latin_america / africa / oceania", required = false) String countryRegion,
            @McpToolParam(description = "语种，逗号分隔：zh_cn / en / fr / ja / es / de / nl / it。须用代码值，展示名无法命中", required = false) String language,
            @McpToolParam(description = "页数区间：lt_10 / between_10_30 / gt_30", required = false) String pageCountRange) {
        String resolvedScope = resolveReportScope(reportScope);
        if (resolvedScope == null) {
            return Mono.just("reportScope 只支持 domestic 或 independent；不传则服务端合并二者。");
        }
        String resolvedFeature = normalizeCsvEnum(reportFeature, REPORT_FEATURES);
        if (resolvedFeature == null) {
            return Mono.just("reportFeature 只支持 deep 或 new_fortune。");
        }
        String resolvedPageCountRange = resolveReportPageCountRange(pageCountRange);
        if (resolvedPageCountRange == null) {
            return Mono.just("pageCountRange 只支持 lt_10、between_10_30 或 gt_30。");
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("page", page);
        params.put("pageSize", pageSize);
        params.put("reportScope", resolvedScope);
        params.put("keyword", keyword);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("reportType", reportType);
        params.put("reportFeature", resolvedFeature);
        params.put("industryCode", industryCode);
        params.put("industryName", industryName);
        params.put("stockCombSymbol", stockCombSymbol);
        params.put("stockName", stockName);
        params.put("institutionCode", institutionCode);
        params.put("institutionName", institutionName);
        params.put("countryRegion", countryRegion);
        params.put("language", language);
        params.put("pageCountRange", resolvedPageCountRange);
        return executeTool("research-report-list", params,
                () -> openApiClient.researchReportList(
                        page, pageSize, resolvedScope, keyword, startDate, endDate, reportType, resolvedFeature,
                        industryCode, industryName, stockCombSymbol, stockName, institutionCode, institutionName,
                        countryRegion, language, resolvedPageCountRange));
    }

    @McpTool(
            name = "research-report-detail",
            description = "查询机构研报详情。reportId 与 webDetailLink 至少传一个；reportId 须来自最新 research-report-list。正文见 content、contentCn、fullContent、fullContentCn"
    )
    public Mono<String> researchReportDetail(
            @McpToolParam(description = "研报 ID，须来自最新 research-report-list；与 webDetailLink 至少传一个", required = false) String reportId,
            @McpToolParam(description = "Alpha 派 Web 详情页链接，可替代 reportId", required = false) String webDetailLink) {
        String detailError = researchReportDetailError(reportId, webDetailLink);
        if (detailError != null) {
            return Mono.just(detailError);
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("reportId", reportId);
        params.put("webDetailLink", webDetailLink);
        return executeTool("research-report-detail", params,
                () -> openApiClient.researchReportDetail(reportId, webDetailLink));
    }

    @McpTool(
            name = "research-report-pdf-download",
            description = "下载机构研报原始 PDF。reportId 须来自最新 research-report-list，且 hasPdf 为真。成功时返回 Base64；阅读正文请优先使用 research-report-parsing-download"
    )
    public Mono<String> researchReportPdfDownload(
            @McpToolParam(description = "研报 ID（从 research-report-list 实时获取）", required = true) String reportId) {
        Map<String, Object> params = Map.of("reportId", reportId);
        return executeTool("research-report-pdf-download", params,
                () -> openApiClient.researchReportPdfDownload(reportId));
    }

    @McpTool(
            name = "research-report-parsing-download",
            description = "下载机构研报深度解析结果。默认 markdown，最适合 AI 阅读；json 返回解析 JSON，zip 返回 Base64。by 默认 organization（按机构），user 为按用户"
    )
    public Mono<String> researchReportParsingDownload(
            @McpToolParam(description = "研报 ID（从 research-report-list 实时获取）", required = true) String reportId,
            @McpToolParam(description = "解析产物类型：markdown（默认）/ json / zip", required = false) String downloadType,
            @McpToolParam(description = "下载身份：organization=按机构（默认）/ user=按用户", required = false) String by) {
        String resolvedType = resolveReportParsingDownloadType(downloadType);
        if (resolvedType == null) {
            return Mono.just("downloadType 只支持 markdown、json 或 zip。");
        }
        String resolvedBy = resolveReportParsingBy(by);
        if (resolvedBy == null) {
            return Mono.just("by 只支持 organization 或 user。");
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("reportId", reportId);
        params.put("downloadType", resolvedType);
        params.put("by", resolvedBy);
        return executeTool("research-report-parsing-download", params,
                () -> openApiClient.researchReportParsingDownload(reportId, resolvedType, resolvedBy));
    }

    @McpTool(
            name = "industry-chain-theme-search",
            description = "搜索产业链题材列表（机构版）。先获取实时 themeHcode，再查详情、行情或成分股。收益率为小数口径"
    )
    public Mono<String> industryChainThemeSearch(
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20，最大 100", required = false) Integer pageSize,
            @McpToolParam(description = "题材名称关键词，模糊匹配", required = false) String keyword,
            @McpToolParam(description = "申万行业名称关键词", required = false) String swIndustryName,
            @McpToolParam(description = "为 true 时仅返回精选题材", required = false) Boolean selectedOnly) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("page", page);
        params.put("pageSize", pageSize);
        params.put("keyword", keyword);
        params.put("swIndustryName", swIndustryName);
        params.put("selectedOnly", selectedOnly);
        return executeTool("industry-chain-theme-search", params,
                () -> openApiClient.industryChainThemeSearch(page, pageSize, keyword, swIndustryName, selectedOnly));
    }

    @McpTool(
            name = "industry-chain-theme-detail",
            description = "查询产业链题材详情（机构版）。themeHcode 与 themeName 二选一；themeHcode 须来自最新 industry-chain-theme-search"
    )
    public Mono<String> industryChainThemeDetail(
            @McpToolParam(description = "题材编码，与 themeName 二选一", required = false) String themeHcode,
            @McpToolParam(description = "题材精确名称，与 themeHcode 二选一", required = false) String themeName) {
        String identifierError = exclusiveIdentifierError(themeHcode, themeName, "themeHcode", "themeName");
        if (identifierError != null) {
            return Mono.just(identifierError);
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("themeHcode", themeHcode);
        params.put("themeName", themeName);
        return executeTool("industry-chain-theme-detail", params,
                () -> openApiClient.industryChainThemeDetail(themeHcode, themeName));
    }

    @McpTool(
            name = "industry-chain-theme-quote",
            description = "查询产业链题材行情序列（机构版）。themeHcode 与 indexCode 二选一。收益率为小数口径，例如 0.008885 表示约 0.8885%"
    )
    public Mono<String> industryChainThemeQuote(
            @McpToolParam(description = "题材编码，与 indexCode 二选一", required = false) String themeHcode,
            @McpToolParam(description = "题材指数代码，与 themeHcode 二选一", required = false) String indexCode,
            @McpToolParam(description = "开始日期，格式：YYYY-MM-DD；缺省时为结束日期往前 12 个月", required = false) String startDate,
            @McpToolParam(description = "结束日期，格式：YYYY-MM-DD；缺省时为最新有数据的交易日", required = false) String endDate,
            @McpToolParam(description = "为 true 时仅返回交易日", required = false) Boolean tradingDayOnly) {
        String identifierError = exclusiveIdentifierError(themeHcode, indexCode, "themeHcode", "indexCode");
        if (identifierError != null) {
            return Mono.just(identifierError);
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("themeHcode", themeHcode);
        params.put("indexCode", indexCode);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("tradingDayOnly", tradingDayOnly);
        return executeTool("industry-chain-theme-quote", params,
                () -> openApiClient.industryChainThemeQuote(
                        themeHcode, indexCode, startDate, endDate, tradingDayOnly));
    }

    @McpTool(
            name = "industry-chain-theme-constituents",
            description = "查询产业链题材成分股明细（机构版）。themeHcode 与 themeName 二选一"
    )
    public Mono<String> industryChainThemeConstituents(
            @McpToolParam(description = "题材编码，与 themeName 二选一", required = false) String themeHcode,
            @McpToolParam(description = "题材精确名称，与 themeHcode 二选一", required = false) String themeName,
            @McpToolParam(description = "最低星标数量，范围 0-10", required = false) Integer minStarNum) {
        String identifierError = exclusiveIdentifierError(themeHcode, themeName, "themeHcode", "themeName");
        if (identifierError != null) {
            return Mono.just(identifierError);
        }
        String starError = starNumError(minStarNum);
        if (starError != null) {
            return Mono.just(starError);
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("themeHcode", themeHcode);
        params.put("themeName", themeName);
        params.put("minStarNum", minStarNum);
        return executeTool("industry-chain-theme-constituents", params,
                () -> openApiClient.industryChainThemeConstituents(themeHcode, themeName, minStarNum));
    }

    @McpTool(
            name = "industry-chain-stock-themes",
            description = "按股票代码反查所属产业链题材（机构版）。stockCode 须与交易代码完全一致，如 600519.SH"
    )
    public Mono<String> industryChainStockThemes(
            @McpToolParam(description = "股票代码，如 600519.SH", required = true) String stockCode) {
        Map<String, Object> params = Map.of("stockCode", stockCode);
        return executeTool("industry-chain-stock-themes", params,
                () -> openApiClient.industryChainStockThemes(stockCode));
    }

    @McpTool(
            name = "brokerage-commentary-list",
            description = "搜索机构点评列表。先获取实时 commentId；该 ID 有时效性，不可复用旧示例"
    )
    public Mono<String> brokerageCommentaryList(
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize,
            @McpToolParam(description = "点评范围：all=全部 / valuable=有价值 / regular=常规", required = false) String scope,
            @McpToolParam(description = "匹配标题或正文的关键词", required = false) String keyword,
            @McpToolParam(description = "开始日期，格式：YYYY-MM-DD；均缺省时服务端默认近 30 天", required = false) String startDate,
            @McpToolParam(description = "结束日期，格式：YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "行业编码，逗号分隔", required = false) String industryCode,
            @McpToolParam(description = "行业名称，逗号分隔", required = false) String industryName,
            @McpToolParam(description = "题材编码，逗号分隔", required = false) String subjectCode,
            @McpToolParam(description = "题材名称，逗号分隔", required = false) String subjectName,
            @McpToolParam(description = "股票代码，逗号分隔，如 600519.SH", required = false) String stockSymbol,
            @McpToolParam(description = "股票名称，逗号分隔", required = false) String stockName,
            @McpToolParam(description = "分析师名字，逗号分隔", required = false) String analystName,
            @McpToolParam(description = "分析师 code，逗号分隔", required = false) String analystCode) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("page", page);
        params.put("pageSize", pageSize);
        params.put("scope", scope);
        params.put("keyword", keyword);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("industryCode", industryCode);
        params.put("industryName", industryName);
        params.put("subjectCode", subjectCode);
        params.put("subjectName", subjectName);
        params.put("stockSymbol", stockSymbol);
        params.put("stockName", stockName);
        params.put("analystName", analystName);
        params.put("analystCode", analystCode);
        return executeTool("brokerage-commentary-list", params,
                () -> openApiClient.brokerageCommentaryList(
                        page, pageSize, scope, keyword, startDate, endDate,
                        industryCode, industryName, subjectCode, subjectName, stockSymbol, stockName,
                        analystName, analystCode));
    }

    @McpTool(
            name = "brokerage-commentary-detail",
            description = "查看机构点评详情。commentId 须来自最新 brokerage-commentary-list，支持多个 ID"
    )
    public Mono<String> brokerageCommentaryDetail(
            @McpToolParam(description = "点评 ID，须来自最新列表；多个用逗号分隔", required = true) String commentId) {
        Map<String, Object> params = Map.of("commentId", commentId);
        return executeTool("brokerage-commentary-detail", params,
                () -> openApiClient.brokerageCommentaryDetail(commentId));
    }

    @McpTool(
            name = "brokerage-commentary-event-list",
            description = "业绩点评专属列表。marketScope 必填：ah=A+H / a=A股 / hk=港股"
    )
    public Mono<String> brokerageCommentaryEventList(
            @McpToolParam(description = "市场范围（必填）：ah / a / hk", required = true) String marketScope,
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize,
            @McpToolParam(description = "事件类型，逗号分隔：performance_forecast=业绩预告 / performance_flash=业绩快报 / performance_report=业绩报告", required = false) String eventType,
            @McpToolParam(description = "股票代码，逗号分隔", required = false) String stockSymbol,
            @McpToolParam(description = "开始日期，格式：YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "结束日期，格式：YYYY-MM-DD", required = false) String endDate) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("marketScope", marketScope);
        params.put("page", page);
        params.put("pageSize", pageSize);
        params.put("eventType", eventType);
        params.put("stockSymbol", stockSymbol);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        return executeTool("brokerage-commentary-event-list", params,
                () -> openApiClient.brokerageCommentaryEventList(
                        page, pageSize, marketScope, eventType, stockSymbol, startDate, endDate));
    }

    @McpTool(
            name = "bluebook-batch-list",
            description = "获取蓝宝书批次标题列表（机构版）"
    )
    public Mono<String> bluebookBatchList(
            @McpToolParam(description = "批次类型（必填）：morning=早报 / noon=午报 / evening=晚报 / all=全部", required = true) String batchType,
            @McpToolParam(description = "市场范围（必填）：domestic=国内 / global=全球 / all=全部", required = true) String batchScope,
            @McpToolParam(description = "开始日期，格式：YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "结束日期，格式：YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "关键词", required = false) String keyword,
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("batchType", batchType);
        params.put("batchScope", batchScope);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("keyword", keyword);
        params.put("page", page);
        params.put("pageSize", pageSize);
        return executeTool("bluebook-batch-list", params,
                () -> openApiClient.bluebookBatchList(
                        batchType, batchScope, startDate, endDate, keyword, page, pageSize));
    }

    @McpTool(
            name = "bluebook-topic-list",
            description = "搜索蓝宝书热门话题。完整解读见 bluebook-topic-detail"
    )
    public Mono<String> bluebookTopicList(
            @McpToolParam(description = "批次类型（必填）：morning / noon / evening / all", required = true) String batchType,
            @McpToolParam(description = "市场范围（必填）：domestic / global / all", required = true) String batchScope,
            @McpToolParam(description = "开始日期，格式：YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "结束日期，格式：YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "关键词", required = false) String keyword,
            @McpToolParam(description = "股票代码过滤，逗号分隔，如 BABA.US", required = false) String stockSymbol,
            @McpToolParam(description = "股票名称过滤，逗号分隔", required = false) String stockName,
            @McpToolParam(description = "最低热度", required = false) Integer minHeatLevel,
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("batchType", batchType);
        params.put("batchScope", batchScope);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("keyword", keyword);
        params.put("stockSymbol", stockSymbol);
        params.put("stockName", stockName);
        params.put("minHeatLevel", minHeatLevel);
        params.put("page", page);
        params.put("pageSize", pageSize);
        return executeTool("bluebook-topic-list", params,
                () -> openApiClient.bluebookTopicList(
                        batchType, batchScope, startDate, endDate, keyword,
                        stockSymbol, stockName, minHeatLevel, page, pageSize));
    }

    @McpTool(
            name = "bluebook-topic-detail",
            description = "获取蓝宝书话题详情。国内/全球 topicId 空间不同，batchScope 只能是 domestic 或 global"
    )
    public Mono<String> bluebookTopicDetail(
            @McpToolParam(description = "话题 id", required = true) Long topicId,
            @McpToolParam(description = "市场范围（必填）：domestic=国内 / global=全球", required = true) String batchScope) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("topicId", topicId);
        params.put("batchScope", batchScope);
        return executeTool("bluebook-topic-detail", params,
                () -> openApiClient.bluebookTopicDetail(topicId, batchScope));
    }

    @McpTool(
            name = "points-log-list",
            description = "查询机构积分消费明细（只读，不扣积分）。按 updateTime + lastId 游标增量拉取，每批最多 3000 条"
    )
    public Mono<String> pointsLogList(
            @McpToolParam(description = "游标更新时间，格式：YYYY-MM-DD HH:mm:ss；首次可不传，续拉必须与 lastId 同时传", required = false) String updateTime,
            @McpToolParam(description = "游标主键 id；首次可不传，续拉必须与 updateTime 同时传", required = false) Long lastId) {
        if (hasOnlyOneCursor(updateTime, lastId)) {
            return Mono.just("updateTime 与 lastId 必须同时传入才能续拉，首次查询两者都不要传。");
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("updateTime", updateTime);
        params.put("lastId", lastId);
        return executeTool("points-log-list", params, () -> openApiClient.pointsLogList(updateTime, lastId));
    }

    @McpTool(
            name = "social-account-search",
            description = "搜索社媒公众号列表（机构版仅检索，无订阅能力）"
    )
    public Mono<String> socialAccountSearch(
            @McpToolParam(description = "搜索词", required = false) String word,
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页数量，默认 20，最大 100", required = false) Integer pageSize) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("word", word);
        params.put("pageNum", pageNum);
        params.put("pageSize", pageSize);
        return executeTool("social-account-search", params,
                () -> openApiClient.socialAccountSearch(word, pageNum, pageSize));
    }

    @McpTool(
            name = "social-article-list",
            description = "搜索社媒公众号文章列表。先获取实时文章 id，再查 social-article-detail"
    )
    public Mono<String> socialArticleList(
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页数量，默认 10，最大 100", required = false) Integer pageSize,
            @McpToolParam(description = "搜索词", required = false) String word,
            @McpToolParam(description = "行业编码，逗号分隔", required = false) String industry,
            @McpToolParam(description = "股票代码，逗号分隔，如 600519.SH", required = false) String stock,
            @McpToolParam(description = "机构编码，逗号分隔", required = false) String institution,
            @McpToolParam(description = "开始日期，格式：YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "结束日期，格式：YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "来源名称", required = false) String sourceName,
            @McpToolParam(description = "业务类型：1=券商公众号 / 2=产业研究 / 3=公司官方", required = false) Integer psnWrite,
            @McpToolParam(description = "是否排除 content 字段（性能优化；当前服务端可能仍返回正文）", required = false) Boolean excludeContent) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pageNum", pageNum);
        params.put("pageSize", pageSize);
        params.put("word", word);
        params.put("industry", industry);
        params.put("stock", stock);
        params.put("institution", institution);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("sourceName", sourceName);
        params.put("psnWrite", psnWrite);
        params.put("excludeContent", excludeContent);
        return executeTool("social-article-list", params,
                () -> openApiClient.socialArticleList(
                        pageNum, pageSize, word, industry, stock, institution,
                        startDate, endDate, sourceName, psnWrite, excludeContent));
    }

    @McpTool(
            name = "social-article-detail",
            description = "查询社媒公众号文章详情。文章 id 须来自最新 social-article-list；优先阅读 markdown 正文"
    )
    public Mono<String> socialArticleDetail(
            @McpToolParam(description = "文章 id（须来自最新 social-article-list）", required = true) String id,
            @McpToolParam(description = "文章供应商 id；列表通常不含该字段，不传时发送字符串 \"null\"", required = false) String supplierId) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", id);
        params.put("supplierId", supplierId);
        return executeTool("social-article-detail", params,
                () -> openApiClient.socialArticleDetail(id, supplierId));
    }

    @McpTool(
            name = "meeting-minutes-list",
            description = "搜索港美股会议纪要列表（机构版）。meetingMarketType 每次只能传 HK 或 US；需同时覆盖港股与美股时分别调用两次"
    )
    public Mono<String> meetingMinutesList(
            @McpToolParam(description = "会议市场（必填）：HK=港股 / US=美股，每次只能查一个", required = true) String meetingMarketType,
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页条数，默认 20，建议 1-100", required = false) Integer pageSize,
            @McpToolParam(description = "关键词，匹配标题、摘要、正文等", required = false) String keyword,
            @McpToolParam(description = "会议时间起，格式：YYYY-MM-DD 或 yyyy-MM-dd HH:mm:ss", required = false) String beginTime,
            @McpToolParam(description = "会议时间止，格式：YYYY-MM-DD 或 yyyy-MM-dd HH:mm:ss", required = false) String endTime,
            @McpToolParam(description = "标签，逗号分隔：executive_attended / new_fortune / china_concept", required = false) String meetingTag,
            @McpToolParam(description = "为 true 时仅检索业绩会", required = false) Boolean performanceMeetingOnly,
            @McpToolParam(description = "行业 code，逗号分隔", required = false) String industryCode,
            @McpToolParam(description = "股票代码，逗号分隔，如 00700.HK、MSFT.US", required = false) String stockSymbol,
            @McpToolParam(description = "机构 code，逗号分隔", required = false) String institutionCode,
            @McpToolParam(description = "时长：lt_30m / between_30m_60m / gt_60m", required = false) String durationCategory) {
        String resolvedMarket = resolveMeetingMarketType(meetingMarketType);
        if (resolvedMarket == null) {
            return Mono.just("meetingMarketType 只支持 HK、US，且每次只能传一个市场。");
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("meetingMarketType", resolvedMarket);
        params.put("pageNum", pageNum);
        params.put("pageSize", pageSize);
        params.put("keyword", keyword);
        params.put("beginTime", beginTime);
        params.put("endTime", endTime);
        params.put("meetingTag", meetingTag);
        params.put("performanceMeetingOnly", performanceMeetingOnly);
        params.put("industryCode", industryCode);
        params.put("stockSymbol", stockSymbol);
        params.put("institutionCode", institutionCode);
        params.put("durationCategory", durationCategory);
        return executeTool("meeting-minutes-list", params,
                () -> openApiClient.meetingMinutesList(
                        resolvedMarket, pageNum, pageSize, keyword, beginTime, endTime, meetingTag,
                        performanceMeetingOnly, industryCode, stockSymbol, institutionCode, durationCategory));
    }

    @McpTool(
            name = "meeting-minutes-detail",
            description = "查看港美股会议纪要详情。roadshowId 须来自最新 meeting-minutes-list；优先阅读 markdownContent"
    )
    public Mono<String> meetingMinutesDetail(
            @McpToolParam(description = "会议/路演 ID（须来自最新 meeting-minutes-list 的 roadshowId）", required = true) String roadshowId,
            @McpToolParam(description = "纪要类型：ai_note=AI结构化纪要 / asr_note=ASR转写；建议取列表 availableNoteTypes[0]", required = false) String noteType) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("roadshowId", roadshowId);
        params.put("noteType", noteType);
        return executeTool("meeting-minutes-detail", params,
                () -> openApiClient.meetingMinutesDetail(roadshowId, noteType));
    }

    @McpTool(
            name = "research-calendar-list",
            description = "查询研究日程列表（机构版），覆盖路演、调研、策略会和行业论坛。时间按北京时间理解；历史查询须显式传 dateFrom"
    )
    public Mono<String> researchCalendarList(
            @McpToolParam(description = "日程类型：all（默认）/ roadshow / investigation / strategy_meeting / industry_forum", required = false) String eventType,
            @McpToolParam(description = "开始日期，格式 YYYY-MM-DD；不传时服务端默认北京时间当天", required = false) String dateFrom,
            @McpToolParam(description = "结束日期，格式 YYYY-MM-DD，包含当天", required = false) String dateTo,
            @McpToolParam(description = "标题、公司、机构等关键词", required = false) String keyword,
            @McpToolParam(description = "市场范围，逗号分隔：A / HK / US；仅适用于 all 或 roadshow", required = false) String marketScope,
            @McpToolParam(description = "机构 code，逗号分隔，精确匹配", required = false) String institutionCode,
            @McpToolParam(description = "机构名称，逗号分隔，模糊匹配", required = false) String institutionName,
            @McpToolParam(description = "行业 code，逗号分隔，精确匹配", required = false) String industryCode,
            @McpToolParam(description = "行业名称，逗号分隔，模糊匹配", required = false) String industryName,
            @McpToolParam(description = "股票代码，逗号分隔，精确匹配，如 600519.SH", required = false) String stockCode,
            @McpToolParam(description = "股票名称，逗号分隔，模糊匹配", required = false) String stockName,
            @McpToolParam(description = "地区过滤对象数组，元素至少含 province 或 city；仅适用于调研、策略会和行业论坛", required = false) List<Map<String, String>> areaFilters,
            @McpToolParam(description = "路演标签，逗号分隔：executive_attendance / new_fortune", required = false) String roadshowLabels,
            @McpToolParam(description = "路演内容类型，逗号分隔：company_communication / performance_meeting / expert_roadshow / company_analysis / industry_analysis", required = false) String roadshowContentTypes,
            @McpToolParam(description = "调研标签，逗号分隔：executive_attendance / recent_intensive / small_scope", required = false) String investigationLabels,
            @McpToolParam(description = "策略会类型，逗号分隔：comprehensive / industry", required = false) String strategyMeetingTypes,
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页条数，默认 20，范围 1-100，且 pageNum × pageSize 不得超过 10000", required = false) Integer pageSize) {
        String resolvedEventType = resolveResearchCalendarEventType(eventType, true);
        if (resolvedEventType == null) {
            return Mono.just("eventType 只支持 all、roadshow、investigation、strategy_meeting、industry_forum。");
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("eventType", resolvedEventType);
        params.put("dateFrom", dateFrom);
        params.put("dateTo", dateTo);
        params.put("keyword", keyword);
        params.put("marketScope", marketScope);
        params.put("institutionCode", institutionCode);
        params.put("institutionName", institutionName);
        params.put("industryCode", industryCode);
        params.put("industryName", industryName);
        params.put("stockCode", stockCode);
        params.put("stockName", stockName);
        params.put("areaFilters", areaFilters);
        params.put("roadshowLabels", roadshowLabels);
        params.put("roadshowContentTypes", roadshowContentTypes);
        params.put("investigationLabels", investigationLabels);
        params.put("strategyMeetingTypes", strategyMeetingTypes);
        params.put("pageNum", pageNum);
        params.put("pageSize", pageSize);
        return executeTool("research-calendar-list", params,
                () -> openApiClient.researchCalendarList(
                        resolvedEventType, dateFrom, dateTo, keyword, marketScope,
                        institutionCode, institutionName, industryCode, industryName, stockCode, stockName,
                        areaFilters, roadshowLabels, roadshowContentTypes, investigationLabels,
                        strategyMeetingTypes, pageNum, pageSize));
    }

    @McpTool(
            name = "research-calendar-detail",
            description = "查询研究日程详情（机构版）。id 与 eventType 必须取自同一条最新 research-calendar-list 结果并成对传入"
    )
    public Mono<String> researchCalendarDetail(
            @McpToolParam(description = "日程 ID，须来自最新 research-calendar-list", required = true) String id,
            @McpToolParam(description = "列表项实际 eventType：roadshow / investigation / strategy_meeting / industry_forum，不可传 all", required = true) String eventType) {
        String resolvedEventType = resolveResearchCalendarEventType(eventType, false);
        if (resolvedEventType == null) {
            return Mono.just("详情 eventType 只支持 roadshow、investigation、strategy_meeting、industry_forum，不可传 all。");
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("id", id);
        params.put("eventType", resolvedEventType);
        return executeTool("research-calendar-detail", params,
                () -> openApiClient.researchCalendarDetail(id, resolvedEventType));
    }

    @McpTool(
            name = "write-report-submit",
            description = "DeepTask 写报告（机构版）：异步提交。返回 taskId 后使用 write-report-status 轮询"
    )
    public Mono<String> writeReportSubmit(
            @McpToolParam(description = "报告主题、问题或任务描述（必填）", required = true) String task,
            @McpToolParam(description = "自定义最终回答阶段的 system prompt", required = false) String answerRole,
            @McpToolParam(description = "检索资料开始日期，格式：YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "检索资料结束日期，格式：YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "是否启用网页搜索", required = false) Boolean webSearch) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("task", task);
        params.put("answerRole", answerRole);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("webSearch", webSearch);
        return executeTool("write-report-submit", params,
                () -> openApiClient.writeReportSubmit(task, answerRole, startDate, endDate, webSearch));
    }

    @McpTool(
            name = "write-report-status",
            description = "DeepTask 写报告（机构版）：查询异步任务状态。status 为 succeeded / failed 时终态；answer 与 references 需完整保留"
    )
    public Mono<String> writeReportStatus(
            @McpToolParam(description = "write-report-submit 返回的 taskId", required = true) String taskId) {
        Map<String, Object> params = Map.of("taskId", taskId);
        return executeTool("write-report-status", params, () -> openApiClient.writeReportStatus(taskId));
    }

    @McpTool(
            name = "slides-ppt-submit",
            description = "Slides 写 PPT（机构版）：仅提交生成任务。返回开放 API taskId，再用 slides-ppt-status 轮询"
    )
    public Mono<String> slidesPptSubmit(
            @McpToolParam(description = "PPT 主题或整体生成要求（必填）", required = true) String question,
            @McpToolParam(description = "演示文稿标题", required = false) String title,
            @McpToolParam(description = "画布比例，默认 16:9", required = false) String aspectRatio,
            @McpToolParam(description = "多页内容指令，用 || 分隔，每段对应一页；不传则按 question 生成一页", required = false) String slideInstructions,
            @McpToolParam(description = "是否生成可编辑 PPTX，默认 true", required = false) Boolean outputPptx,
            @McpToolParam(description = "下载地址有效期（秒），60～604800，默认 3600", required = false) Integer urlExpireSeconds,
            @McpToolParam(description = "是否强制重新生成", required = false) Boolean force) {
        String urlError = urlExpireSecondsError(urlExpireSeconds);
        if (urlError != null) {
            return Mono.just(urlError);
        }
        List<String> instructions = splitSlideInstructions(slideInstructions);
        Map<String, Object> params = buildSlidesParams(
                question, title, aspectRatio, slideInstructions, outputPptx, urlExpireSeconds, force);
        return executeTool("slides-ppt-submit", params,
                () -> openApiClient.slidesPptSubmit(
                        question, title, aspectRatio, instructions, outputPptx, urlExpireSeconds, force));
    }

    @McpTool(
            name = "slides-ppt-status",
            description = "Slides 写 PPT（机构版）：查询任务状态。终态 SUCCESS / FAILED；成功时 result 含 pptxUrl、pdfUrl"
    )
    public Mono<String> slidesPptStatus(
            @McpToolParam(description = "slides 提交接口返回的开放 API taskId（非自定义 taskId）", required = true) String taskId) {
        Map<String, Object> params = Map.of("taskId", taskId);
        return executeTool("slides-ppt-status", params, () -> openApiClient.slidesPptStatus(taskId));
    }

    @McpTool(
            name = "slides-ppt-generate",
            description = "Slides 写 PPT（机构版）：提交并轮询至 SUCCESS / FAILED。默认生成 PPTX；成功时返回 pptxUrl 等下载信息"
    )
    public Mono<String> slidesPptGenerate(
            @McpToolParam(description = "PPT 主题或整体生成要求（必填）", required = true) String question,
            @McpToolParam(description = "演示文稿标题", required = false) String title,
            @McpToolParam(description = "画布比例，默认 16:9", required = false) String aspectRatio,
            @McpToolParam(description = "多页内容指令，用 || 分隔，每段对应一页；不传则按 question 生成一页", required = false) String slideInstructions,
            @McpToolParam(description = "是否生成可编辑 PPTX，默认 true", required = false) Boolean outputPptx,
            @McpToolParam(description = "下载地址有效期（秒），60～604800，默认 3600", required = false) Integer urlExpireSeconds,
            @McpToolParam(description = "是否强制重新生成", required = false) Boolean force) {
        String urlError = urlExpireSecondsError(urlExpireSeconds);
        if (urlError != null) {
            return Mono.just(urlError);
        }
        List<String> instructions = splitSlideInstructions(slideInstructions);
        Map<String, Object> params = buildSlidesParams(
                question, title, aspectRatio, slideInstructions, outputPptx, urlExpireSeconds, force);
        return executeTool("slides-ppt-generate", params,
                () -> openApiClient.slidesPptGenerate(
                        question, title, aspectRatio, instructions, outputPptx, urlExpireSeconds, force));
    }

    @McpTool(
            name = "inst-hot-stock-board-list",
            description = "查询机构热议股票榜单（机构版）。按交易日返回各机构类型（公募/私募/保险等）下的热议个股"
    )
    public Mono<String> instHotStockBoardList(
            @McpToolParam(description = "查询开始日期，格式：YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "查询结束日期，格式：YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "机构类型过滤，逗号分隔：公募、私募、保险；不传则全部", required = false) String instTypeTag,
            @McpToolParam(description = "股票代码过滤，逗号分隔，如 300308.SZ", required = false) String stockComboSymbolTag,
            @McpToolParam(description = "股票名称过滤，逗号分隔", required = false) String stockNameTag,
            @McpToolParam(description = "每个交易日每个机构类型返回的股票数量，默认 10，最大 50", required = false) Integer limit) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("instTypeTag", instTypeTag);
        params.put("stockComboSymbolTag", stockComboSymbolTag);
        params.put("stockNameTag", stockNameTag);
        params.put("limit", limit);
        return executeTool("inst-hot-stock-board-list", params,
                () -> openApiClient.instHotStockBoardList(
                        startDate, endDate, instTypeTag, stockComboSymbolTag, stockNameTag, limit));
    }

    static String resolveMeetingMarketType(String meetingMarketType) {
        if (meetingMarketType == null || meetingMarketType.isBlank()) {
            return null;
        }
        String normalized = meetingMarketType.trim().toUpperCase();
        return "HK".equals(normalized) || "US".equals(normalized) ? normalized : null;
    }

    static String resolveResearchCalendarEventType(String eventType, boolean allowAll) {
        if (eventType == null || eventType.isBlank()) {
            return allowAll ? "all" : null;
        }
        String normalized = eventType.trim().toLowerCase();
        if (!RESEARCH_CALENDAR_EVENT_TYPES.contains(normalized)) {
            return null;
        }
        return allowAll || !"all".equals(normalized) ? normalized : null;
    }

    static String resolveParsingDownloadType(String downloadType) {
        if (downloadType == null || downloadType.isBlank()) {
            return "markdown";
        }
        String normalized = downloadType.trim().toLowerCase();
        return PARSING_DOWNLOAD_TYPES.contains(normalized) ? normalized : null;
    }

    static String resolveReportScope(String reportScope) {
        if (reportScope == null || reportScope.isBlank()) {
            return "";
        }
        String normalized = reportScope.trim().toLowerCase();
        return "domestic".equals(normalized) || "independent".equals(normalized) ? normalized : null;
    }

    static String resolveReportPageCountRange(String pageCountRange) {
        if (pageCountRange == null || pageCountRange.isBlank()) {
            return "";
        }
        String normalized = pageCountRange.trim().toLowerCase();
        return REPORT_PAGE_COUNT_RANGES.contains(normalized) ? normalized : null;
    }

    static String normalizeCsvEnum(String csv, Set<String> allowed) {
        if (csv == null || csv.isBlank()) {
            return "";
        }
        List<String> items = new ArrayList<>();
        for (String part : csv.split(",")) {
            String trimmed = part.trim().toLowerCase();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (!allowed.contains(trimmed)) {
                return null;
            }
            items.add(trimmed);
        }
        return String.join(",", items);
    }

    static String resolveReportParsingDownloadType(String downloadType) {
        if (downloadType == null || downloadType.isBlank()) {
            return "markdown";
        }
        String normalized = downloadType.trim().toLowerCase();
        return REPORT_PARSING_DOWNLOAD_TYPES.contains(normalized) ? normalized : null;
    }

    static String resolveReportParsingBy(String by) {
        if (by == null || by.isBlank()) {
            return "organization";
        }
        String normalized = by.trim().toLowerCase();
        return "organization".equals(normalized) || "user".equals(normalized) ? normalized : null;
    }

    static String researchReportDetailError(String reportId, String webDetailLink) {
        boolean hasReportId = reportId != null && !reportId.isBlank();
        boolean hasLink = webDetailLink != null && !webDetailLink.isBlank();
        if (!hasReportId && !hasLink) {
            return "reportId 与 webDetailLink 至少传一个。";
        }
        return null;
    }

    static String exclusiveIdentifierError(String first, String second, String firstName, String secondName) {
        boolean hasFirst = first != null && !first.isBlank();
        boolean hasSecond = second != null && !second.isBlank();
        if (hasFirst && hasSecond) {
            return firstName + " 与 " + secondName + " 只能传一个。";
        }
        if (!hasFirst && !hasSecond) {
            return firstName + " 与 " + secondName + " 必须二选一。";
        }
        return null;
    }

    static String starNumError(Integer minStarNum) {
        if (minStarNum == null) {
            return null;
        }
        if (minStarNum < 0 || minStarNum > 10) {
            return "minStarNum 取值范围为 0 到 10。";
        }
        return null;
    }

    static boolean hasOnlyOneCursor(String updateTime, Long lastId) {
        boolean hasTime = updateTime != null && !updateTime.isBlank();
        boolean hasId = lastId != null;
        return hasTime != hasId;
    }

    static List<String> splitSlideInstructions(String slideInstructions) {
        if (slideInstructions == null || slideInstructions.isBlank()) {
            return List.of();
        }
        List<String> items = new ArrayList<>();
        for (String part : slideInstructions.split("\\|\\|")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                items.add(trimmed);
            }
        }
        return items;
    }

    static String urlExpireSecondsError(Integer urlExpireSeconds) {
        if (urlExpireSeconds == null) {
            return null;
        }
        if (urlExpireSeconds < 60 || urlExpireSeconds > 604_800) {
            return "urlExpireSeconds 必须在 60～604800 之间。";
        }
        return null;
    }

    private static Map<String, Object> buildSlidesParams(String question,
                                                         String title,
                                                         String aspectRatio,
                                                         String slideInstructions,
                                                         Boolean outputPptx,
                                                         Integer urlExpireSeconds,
                                                         Boolean force) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("question", question);
        params.put("title", title);
        params.put("aspectRatio", aspectRatio);
        params.put("slideInstructions", slideInstructions);
        params.put("outputPptx", outputPptx);
        params.put("urlExpireSeconds", urlExpireSeconds);
        params.put("force", force);
        return params;
    }

    private Mono<String> executeTool(String toolName, Map<String, Object> params, Supplier<Mono<String>> action) {
        return McpRequestContext.getAppAgent()
                .flatMap(appAgent -> {
                    long startMs = System.currentTimeMillis();
                    log.info("[MCP Tool] 开始调用 tool={}, app-agent={}, params={}", toolName, appAgent, params);
                    return action.get()
                            .switchIfEmpty(Mono.just("工具调用完成，但未返回任何内容。"))
                            .map(result -> result == null || result.isBlank()
                                    ? "工具调用完成，但返回内容为空。"
                                    : result)
                            .doOnSuccess(result -> log.info(
                                    "[MCP Tool] 调用成功 tool={}, app-agent={}, elapsedMs={}, resultLength={}",
                                    toolName, appAgent, System.currentTimeMillis() - startMs,
                                    result == null ? 0 : result.length()))
                            .doOnError(ex -> log.error(
                                    "[MCP Tool] 调用失败 tool={}, app-agent={}, params={}, elapsedMs={}, error={}",
                                    toolName, appAgent, params, System.currentTimeMillis() - startMs, ex.getMessage(), ex));
                });
    }
}
