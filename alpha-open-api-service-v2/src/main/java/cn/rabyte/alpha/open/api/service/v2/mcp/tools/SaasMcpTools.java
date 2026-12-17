package cn.rabyte.alpha.open.api.service.v2.mcp.tools;

import cn.rabyte.alpha.open.api.service.v2.client.SaasOpenApiClient;
import cn.rabyte.alpha.open.api.service.v2.security.McpRequestContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * SaaS MCP 工具，对应 alphapai-research skill 中与机构版路径不同或 SaaS 独有的能力。
 * 与机构版同名的能力使用 saas- 前缀，避免工具名冲突。
 */
@Service
public class SaasMcpTools {

    private static final Logger log = LoggerFactory.getLogger(SaasMcpTools.class);

    private static final Set<String> PARSING_TYPES = Set.of("markdown", "json", "zip");

    private static final Set<String> REPORT_SCOPES = Set.of("domestic", "foreign", "independent");

    private static final Set<String> REPORT_FEATURES = Set.of("deep", "new_fortune");

    private static final Set<String> REPORT_PAGE_RANGES = Set.of("lt_10", "between_10_30", "gt_30");

    private static final Set<String> DOCUMENT_TYPES = Set.of("report", "announcement");

    private static final Set<String> COMMENT_SCOPES = Set.of("all", "valuable", "regular");

    private static final Set<String> EVENT_MARKETS = Set.of("ah", "a", "hk");

    private static final Set<String> MEETING_MARKETS = Set.of("A", "HK", "US");

    private static final Set<String> NOTE_TYPES = Set.of("ai_note", "asr_note");

    private static final Set<String> QA_MODES = Set.of("Flash", "Think");

    private static final Set<String> A2A_SCOPES = Set.of("public", "user");

    private static final Set<String> A2A_SORTS = Set.of("invokeCount", "publishTime");

    private static final Set<Integer> A2A_MODEL_LEVELS = Set.of(1, 3, 4);

    private static final Set<String> A2A_TASK_MODES = Set.of("workAgent", "daAgent", "docSearcher");

    private static final Set<String> BOOKING_SCOPES = Set.of("my", "organization");

    private static final Set<String> GENERATED_SCOPES = Set.of("my", "organization", "shared_with_me");

    private static final Set<String> POINT_DIRECTIONS = Set.of("INCOME", "EXPENSE", "INVALID");

    private final SaasOpenApiClient client;

    public SaasMcpTools(SaasOpenApiClient client) {
        this.client = client;
    }

    @McpTool(name = "saas-announcement-list", description = "查询公告列表（SaaS）。先取实时 announcementId，该 ID 有时效，不可复用旧值")
    public Mono<String> announcementList(
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页条数，默认 20，最大 100", required = false) Integer pageSize,
            @McpToolParam(description = "标题短语匹配", required = false) String keyword,
            @McpToolParam(description = "报告期起，YYYY-MM-DD。这是报告期不是发布日", required = false) String endDateFrom,
            @McpToolParam(description = "报告期止，YYYY-MM-DD", required = false) String endDateTo,
            @McpToolParam(description = "实际挂网时间起，YYYY-MM-DD", required = false) String publishFrom,
            @McpToolParam(description = "实际挂网时间止，YYYY-MM-DD", required = false) String publishTo,
            @McpToolParam(description = "行业 code，逗号分隔", required = false) String industryCode,
            @McpToolParam(description = "行业名称，逗号分隔", required = false) String industryName,
            @McpToolParam(description = "股票代码，逗号分隔，如 600519.SH", required = false) String stockCode,
            @McpToolParam(description = "股票名称，逗号分隔", required = false) String stockName,
            @McpToolParam(description = "市场，逗号分隔：A / HK / US", required = false) String market,
            @McpToolParam(description = "公告类型 code，逗号分隔", required = false) String announcementTypeCode,
            @McpToolParam(description = "公告类型名称，逗号分隔", required = false) String announcementType,
            @McpToolParam(description = "排序字段：actual_publish_time / publish_time / end_date / score", required = false) String sortBy,
            @McpToolParam(description = "排序方向：asc / desc。查最新用 desc", required = false) String sortOrder) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("pageNum", pageNum);
        params.put("pageSize", pageSize);
        params.put("keyword", keyword);
        params.put("stockCode", stockCode);
        return execute("saas-announcement-list", params, () -> client.announcementList(
                pageNum, pageSize, keyword, endDateFrom, endDateTo, publishFrom, publishTo,
                industryCode, industryName, stockCode, stockName, market,
                announcementTypeCode, announcementType, sortBy, sortOrder));
    }

    @McpTool(name = "saas-announcement-parsing-download", description = "下载公告深度解析（SaaS）。默认 markdown，适合阅读；也可 json 或 zip。仅在用户明确要下载具体公告时调用")
    public Mono<String> announcementParsingDownload(
            @McpToolParam(description = "公告 ID，来自 saas-announcement-list", required = true) String id,
            @McpToolParam(description = "解析类型：markdown（默认）/ json / zip", required = false) String downloadType) {
        String resolved = resolveEnum(downloadType, PARSING_TYPES, "markdown");
        if (resolved == null) {
            return Mono.just("downloadType 只支持 markdown、json 或 zip。");
        }
        return execute("saas-announcement-parsing-download", Map.of("id", id, "downloadType", resolved),
                () -> client.announcementParsingDownload(id, resolved));
    }

    @McpTool(name = "saas-announcement-pdf-download", description = "下载公告原始 PDF（SaaS）。仅当用户明确要原始 PDF 且 hasPdf 为真时调用。成功返回 Base64")
    public Mono<String> announcementPdfDownload(
            @McpToolParam(description = "公告 ID，来自 saas-announcement-list", required = true) String id) {
        return execute("saas-announcement-pdf-download", Map.of("id", id), () -> client.announcementPdfDownload(id));
    }

    @McpTool(name = "saas-research-report-list", description = "搜索机构研报列表（SaaS）。reportScope 必填：domestic 内资 / foreign 外资 / independent 独立。枚举必须用代码值。先取实时 reportId")
    public Mono<String> researchReportList(
            @McpToolParam(description = "研报范围，必填：domestic / foreign / independent", required = true) String reportScope,
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize,
            @McpToolParam(description = "关键词", required = false) String keyword,
            @McpToolParam(description = "开始日期 YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "结束日期 YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "研报类型，逗号分隔：macro/strategy/industry/company/hk_research/us_research/fixed_income/exchange_rate/financial_engineering/esg/daily/stock_recommend/fund/new_stock/other", required = false) String reportType,
            @McpToolParam(description = "特征，逗号分隔：deep / new_fortune", required = false) String reportFeature,
            @McpToolParam(description = "行业 code，逗号分隔", required = false) String industryCode,
            @McpToolParam(description = "行业名称，逗号分隔", required = false) String industryName,
            @McpToolParam(description = "股票代码，逗号分隔，如 603380.SH", required = false) String stockCombSymbol,
            @McpToolParam(description = "股票名称，逗号分隔", required = false) String stockName,
            @McpToolParam(description = "发布机构 code，逗号分隔。这是筛选条件", required = false) String institutionCode,
            @McpToolParam(description = "发布机构名称，逗号分隔", required = false) String institutionName,
            @McpToolParam(description = "国家或地区代码，逗号分隔，如 china、united_states", required = false) String countryRegion,
            @McpToolParam(description = "语种代码，逗号分隔：zh_cn/en/fr/ja/es/de/nl/it", required = false) String language,
            @McpToolParam(description = "页数区间：lt_10 / between_10_30 / gt_30", required = false) String pageCountRange) {
        String scope = resolveEnum(reportScope, REPORT_SCOPES, null);
        if (scope == null) {
            return Mono.just("reportScope 必填，只支持 domestic、foreign 或 independent。");
        }
        String feature = normalizeCsvEnum(reportFeature, REPORT_FEATURES);
        if (feature == null) {
            return Mono.just("reportFeature 只支持 deep 或 new_fortune。");
        }
        String pageRange = resolveEnum(pageCountRange, REPORT_PAGE_RANGES, "");
        if (pageRange == null) {
            return Mono.just("pageCountRange 只支持 lt_10、between_10_30 或 gt_30。");
        }
        Map<String, Object> params = Map.of("reportScope", scope, "keyword", keyword == null ? "" : keyword);
        return execute("saas-research-report-list", params, () -> client.researchReportList(
                page, pageSize, scope, keyword, startDate, endDate, reportType, feature,
                industryCode, industryName, stockCombSymbol, stockName, institutionCode, institutionName,
                countryRegion, language, pageRange));
    }

    @McpTool(name = "saas-research-report-detail", description = "查询机构研报详情（SaaS）。reportId 必须来自最新 saas-research-report-list")
    public Mono<String> researchReportDetail(
            @McpToolParam(description = "研报 ID", required = true) String reportId) {
        return execute("saas-research-report-detail", Map.of("reportId", reportId),
                () -> client.researchReportDetail(reportId));
    }

    @McpTool(name = "saas-research-report-pdf-download", description = "下载研报原始 PDF（SaaS）。仅当用户明确要 PDF 且 hasPdf 为真。成功返回 Base64")
    public Mono<String> researchReportPdfDownload(
            @McpToolParam(description = "研报 ID", required = true) String reportId) {
        return execute("saas-research-report-pdf-download", Map.of("reportId", reportId),
                () -> client.researchReportPdfDownload(reportId));
    }

    @McpTool(name = "saas-research-report-parsing-download", description = "下载研报或公告深度解析（SaaS）。默认 markdown。仅在用户明确下载具体文档时调用")
    public Mono<String> researchReportParsingDownload(
            @McpToolParam(description = "文档 ID", required = true) String documentId,
            @McpToolParam(description = "文档类型：report 或 announcement", required = true) String documentType,
            @McpToolParam(description = "解析类型：markdown（默认）/ json / zip", required = false) String downloadType) {
        String type = resolveEnum(documentType, DOCUMENT_TYPES, null);
        if (type == null) {
            return Mono.just("documentType 只支持 report 或 announcement。");
        }
        String resolved = resolveEnum(downloadType, PARSING_TYPES, "markdown");
        if (resolved == null) {
            return Mono.just("downloadType 只支持 markdown、json 或 zip。");
        }
        return execute("saas-research-report-parsing-download",
                Map.of("documentId", documentId, "documentType", type, "downloadType", resolved),
                () -> client.researchReportParsingDownload(documentId, type, resolved));
    }

    @McpTool(name = "saas-brokerage-commentary-list", description = "搜索券商点评列表（SaaS）。先取实时 commentId")
    public Mono<String> brokerageCommentaryList(
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize,
            @McpToolParam(description = "范围：all / valuable / regular", required = false) String commentScope,
            @McpToolParam(description = "匹配标题或正文", required = false) String keyword,
            @McpToolParam(description = "开始日期 YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "结束日期 YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "行业编码，逗号分隔", required = false) String industryCode,
            @McpToolParam(description = "行业名称，逗号分隔", required = false) String industryName,
            @McpToolParam(description = "题材编码，逗号分隔", required = false) String subjectCode,
            @McpToolParam(description = "题材名称，逗号分隔", required = false) String subjectName,
            @McpToolParam(description = "股票代码，逗号分隔", required = false) String stockCombSymbol,
            @McpToolParam(description = "股票名称，逗号分隔", required = false) String stockName) {
        String scope = resolveEnum(commentScope, COMMENT_SCOPES, "");
        if (scope == null) {
            return Mono.just("commentScope 只支持 all、valuable 或 regular。");
        }
        return execute("saas-brokerage-commentary-list", Map.of("commentScope", scope),
                () -> client.brokerageCommentaryList(
                        page, pageSize, scope, keyword, startDate, endDate,
                        industryCode, industryName, subjectCode, subjectName, stockCombSymbol, stockName));
    }

    @McpTool(name = "saas-brokerage-commentary-detail", description = "查看点评详情（SaaS）。commentId 来自最新列表，可逗号分隔多个")
    public Mono<String> brokerageCommentaryDetail(
            @McpToolParam(description = "点评 ID，多个用逗号分隔", required = true) String commentId) {
        return execute("saas-brokerage-commentary-detail", Map.of("commentId", commentId),
                () -> client.brokerageCommentaryDetail(commentId));
    }

    @McpTool(name = "saas-brokerage-commentary-event-list", description = "业绩点评专属列表（SaaS）。marketScope 必填")
    public Mono<String> brokerageCommentaryEventList(
            @McpToolParam(description = "市场范围，必填：ah / a / hk", required = true) String marketScope,
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize,
            @McpToolParam(description = "事件类型，逗号分隔：performance_forecast / performance_flash / performance_report", required = false) String eventType,
            @McpToolParam(description = "股票代码，逗号分隔", required = false) String stockCombSymbol,
            @McpToolParam(description = "开始日期 YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "结束日期 YYYY-MM-DD", required = false) String endDate) {
        String market = resolveEnum(marketScope, EVENT_MARKETS, null);
        if (market == null) {
            return Mono.just("marketScope 必填，只支持 ah、a 或 hk。");
        }
        return execute("saas-brokerage-commentary-event-list", Map.of("marketScope", market),
                () -> client.brokerageCommentaryEventList(page, pageSize, market, eventType, stockCombSymbol, startDate, endDate));
    }

    @McpTool(name = "saas-bluebook-batch-list", description = "蓝宝书批次列表（SaaS）")
    public Mono<String> bluebookBatchList(
            @McpToolParam(description = "批次类型，如 all", required = true) String batchType,
            @McpToolParam(description = "范围，如 all / domestic", required = true) String batchScope,
            @McpToolParam(description = "开始日期 YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "结束日期 YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "关键词；传空字符串表示不过滤关键词", required = false) String keyword,
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize) {
        return execute("saas-bluebook-batch-list", Map.of("batchType", batchType, "batchScope", batchScope),
                () -> client.bluebookBatchList(batchType, batchScope, startDate, endDate, keyword, page, pageSize));
    }

    @McpTool(name = "saas-bluebook-topic-list", description = "蓝宝书热门话题列表（SaaS）")
    public Mono<String> bluebookTopicList(
            @McpToolParam(description = "批次类型，如 all", required = true) String batchType,
            @McpToolParam(description = "范围，如 domestic。详情的 scope 必须与列表一致", required = true) String batchScope,
            @McpToolParam(description = "开始日期 YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "结束日期 YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "关键词", required = false) String keyword,
            @McpToolParam(description = "股票代码，逗号分隔", required = false) String stockComboSymbolTag,
            @McpToolParam(description = "股票名称，逗号分隔", required = false) String stockNameTag,
            @McpToolParam(description = "最低热度", required = false) Integer minHeatLevel,
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize) {
        return execute("saas-bluebook-topic-list", Map.of("batchScope", batchScope),
                () -> client.bluebookTopicList(
                        batchType, batchScope, startDate, endDate, keyword,
                        stockComboSymbolTag, stockNameTag, minHeatLevel, page, pageSize));
    }

    @McpTool(name = "saas-bluebook-topic-detail", description = "蓝宝书话题详情（SaaS）。batchScope 必须与查出该 topicId 的列表一致")
    public Mono<String> bluebookTopicDetail(
            @McpToolParam(description = "话题 ID", required = true) Long topicId,
            @McpToolParam(description = "范围，与 topic-list 一致，如 domestic", required = true) String batchScope) {
        return execute("saas-bluebook-topic-detail", Map.of("topicId", topicId, "batchScope", batchScope),
                () -> client.bluebookTopicDetail(topicId, batchScope));
    }

    @McpTool(name = "saas-meeting-minutes-list", description = "搜索公开会议纪要（SaaS）。每次只能查一个市场：A、HK 或 US。先取实时 roadshowId，并查看 availableNoteTypes")
    public Mono<String> meetingMinutesList(
            @McpToolParam(description = "市场，必填：A / HK / US。每次只能传一个", required = true) String meetingMarketType,
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页条数，默认 20，最大 100", required = false) Integer pageSize,
            @McpToolParam(description = "关键词", required = false) String keyword,
            @McpToolParam(description = "会议时间起点，YYYY-MM-DD 或 YYYY-MM-DD HH:mm:ss", required = false) String beginTime,
            @McpToolParam(description = "会议时间终点", required = false) String endTime,
            @McpToolParam(description = "标签，逗号分隔：executive_attended / new_fortune / china_concept", required = false) String meetingTag,
            @McpToolParam(description = "内容类型，逗号分隔：company_communication/performance_meeting/expert_communication/company_analysis/industry_analysis/conference/fund_manager_view", required = false) String contentType,
            @McpToolParam(description = "行业 code，逗号分隔", required = false) String industryCode,
            @McpToolParam(description = "股票代码，逗号分隔", required = false) String stockSymbol,
            @McpToolParam(description = "机构 code，逗号分隔", required = false) String institutionCode,
            @McpToolParam(description = "时长：lt_30m / between_30m_60m / gt_60m", required = false) String durationCategory) {
        String market = resolveMeetingMarket(meetingMarketType);
        if (market == null) {
            return Mono.just("meetingMarketType 必填，且每次只能是 A、HK 或 US 之一。");
        }
        return execute("saas-meeting-minutes-list", Map.of("meetingMarketType", market),
                () -> client.meetingMinutesList(
                        market, pageNum, pageSize, keyword, beginTime, endTime, meetingTag, contentType,
                        industryCode, stockSymbol, institutionCode, durationCategory));
    }

    @McpTool(name = "saas-meeting-minutes-detail", description = "查看公开会议纪要详情（SaaS）。noteType 必须落在该记录的 availableNoteTypes 内")
    public Mono<String> meetingMinutesDetail(
            @McpToolParam(description = "roadshowId，来自最新列表", required = true) String roadshowId,
            @McpToolParam(description = "纪要类型：ai_note 或 asr_note", required = true) String noteType) {
        String note = resolveEnum(noteType, NOTE_TYPES, null);
        if (note == null) {
            return Mono.just("noteType 只支持 ai_note 或 asr_note。");
        }
        return execute("saas-meeting-minutes-detail", Map.of("roadshowId", roadshowId, "noteType", note),
                () -> client.meetingMinutesDetail(roadshowId, note));
    }

    @McpTool(name = "hot-stock-board-list", description = "机构热议股票榜单（SaaS）。机构类型：公募、私募、保险")
    public Mono<String> hotStockBoardList(
            @McpToolParam(description = "开始日期 YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "结束日期 YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "机构类型，逗号分隔：公募、私募、保险", required = false) String instTypeTag,
            @McpToolParam(description = "股票代码，逗号分隔", required = false) String stockComboSymbolTag,
            @McpToolParam(description = "股票名称，逗号分隔", required = false) String stockNameTag,
            @McpToolParam(description = "每个交易日每个机构类型返回数量，默认 10，最大 50", required = false) Integer limit) {
        if (limit != null && (limit < 1 || limit > 50)) {
            return Mono.just("limit 取值范围为 1 到 50。");
        }
        return execute("hot-stock-board-list", Map.of("limit", limit == null ? 10 : limit),
                () -> client.hotStockBoardList(startDate, endDate, instTypeTag, stockComboSymbolTag, stockNameTag, limit));
    }

    @McpTool(name = "da-query", description = "金融数据自然语言查询（SaaS）。查询个股财务、行情、指数、基金、债券等结构化数据。只接受 question")
    public Mono<String> daQuery(
            @McpToolParam(description = "自然语言问题，如：比亚迪的近期财报", required = true) String question) {
        return execute("da-query", Map.of("question", question), () -> client.daQuery(question));
    }

    @McpTool(name = "qa", description = "PaiPai 问答（SaaS，异步提交并轮询）。Flash 适合单点事实，Think 适合更广检索。深度研究请改用 Agent 工具。回答需完整呈现 answer 与 references")
    public Mono<String> qa(
            @McpToolParam(description = "问题", required = true) String question,
            @McpToolParam(description = "模式：Flash（默认）或 Think", required = false) String mode,
            @McpToolParam(description = "多轮上下文，按顺序传入", required = false) List<String> context,
            @McpToolParam(description = "是否联网搜索", required = false) Boolean webSearch,
            @McpToolParam(description = "是否深度推理", required = false) Boolean deepReasoning,
            @McpToolParam(description = "是否自动路由，默认 true", required = false) Boolean autoRoute,
            @McpToolParam(description = "资料开始日期 YYYY-MM-DD", required = false) String startTime,
            @McpToolParam(description = "资料结束日期 YYYY-MM-DD", required = false) String endTime) {
        String resolvedMode = mode == null || mode.isBlank() ? "Flash" : mode.trim();
        if (!QA_MODES.contains(resolvedMode)) {
            return Mono.just("mode 只支持 Flash 或 Think。");
        }
        return execute("qa", Map.of("question", question, "mode", resolvedMode),
                () -> client.qa(question, context, resolvedMode, webSearch, deepReasoning, autoRoute, startTime, endTime));
    }

    @McpTool(name = "watchlist-list", description = "查询自选股列表（SaaS 新接口）。不传 groupCode 表示查全部，不要传空字符串")
    public Mono<String> watchlistList(
            @McpToolParam(description = "分组编码。不传查全部", required = false) String groupCode,
            @McpToolParam(description = "为 true 时返回全部自选并用 inGroup 标记是否在指定分组", required = false) Boolean checkGroup) {
        return execute("watchlist-list", Map.of("groupCode", groupCode == null ? "" : groupCode),
                () -> client.watchlistList(groupCode, checkGroup));
    }

    @McpTool(name = "watchlist-exist", description = "查询某只股票是否已自选，按分组返回")
    public Mono<String> watchlistExist(
            @McpToolParam(description = "股票代码，如 600519.SH", required = true) String stockCode) {
        return execute("watchlist-exist", Map.of("stockCode", stockCode), () -> client.watchlistExist(stockCode));
    }

    @McpTool(name = "watchlist-num", description = "查询关注数量，口径是股票乘分组的关注记录数")
    public Mono<String> watchlistNum() {
        return execute("watchlist-num", Map.of(), client::watchlistNum);
    }

    @McpTool(name = "watchlist-group-list", description = "查询自选分组列表，不含默认分组")
    public Mono<String> watchlistGroupList() {
        return execute("watchlist-group-list", Map.of(), client::watchlistGroupList);
    }

    @McpTool(name = "watchlist-group-add", description = "新增自选分组。写操作，调用前须已得到用户对分组名称的明确同意。接口不返回新分组编码，需再查 watchlist-group-list")
    public Mono<String> watchlistGroupAdd(
            @McpToolParam(description = "分组名称", required = true) String groupName) {
        return execute("watchlist-group-add", Map.of("groupName", groupName), () -> client.watchlistGroupAdd(groupName));
    }

    @McpTool(name = "watchlist-follow", description = "批量关注个股。写操作，调用前须已得到用户对代码和分组的明确同意。不传 groupCode 进入默认分组")
    public Mono<String> watchlistFollow(
            @McpToolParam(description = "股票代码，逗号分隔，如 600519.SH,000858.SZ", required = true) String stockCodes,
            @McpToolParam(description = "目标分组编码", required = false) String groupCode) {
        return execute("watchlist-follow", Map.of("stockCodes", stockCodes), () -> client.watchlistFollow(stockCodes, groupCode));
    }

    @McpTool(name = "watchlist-unfollow", description = "批量取消关注。写操作，调用前须已得到用户明确同意。不传 groupCode 会从所有分组移除")
    public Mono<String> watchlistUnfollow(
            @McpToolParam(description = "股票代码，逗号分隔", required = true) String stockCodes,
            @McpToolParam(description = "只移除该分组内的关注。不传则从所有分组移除", required = false) String groupCode) {
        return execute("watchlist-unfollow", Map.of("stockCodes", stockCodes), () -> client.watchlistUnfollow(stockCodes, groupCode));
    }

    @McpTool(name = "watchlist-group-delete", description = "删除自选分组，并连带删除组内关注。必须先得到用户明确同意，再传 confirm=yes")
    public Mono<String> watchlistGroupDelete(
            @McpToolParam(description = "分组编码，逗号分隔", required = true) String groupCodes,
            @McpToolParam(description = "用户已明确同意时传 yes", required = true) String confirm) {
        if (!confirmed(confirm)) {
            return Mono.just("删除分组会连带删除组内关注。请先向用户确认，同意后再传 confirm=yes。");
        }
        return execute("watchlist-group-delete", Map.of("groupCodes", groupCodes), () -> client.watchlistGroupDelete(groupCodes));
    }

    @McpTool(name = "social-account-list", description = "查询可订阅公众号列表（SaaS）")
    public Mono<String> socialAccountList() {
        return execute("social-account-list", Map.of(), client::socialAccountList);
    }

    @McpTool(name = "saas-social-account-search", description = "搜索公众号（SaaS）")
    public Mono<String> socialAccountSearch(
            @McpToolParam(description = "搜索词", required = true) String word,
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize) {
        return execute("saas-social-account-search", Map.of("word", word),
                () -> client.socialAccountSearch(word, pageNum, pageSize));
    }

    @McpTool(name = "social-account-detail", description = "公众号详情（SaaS）。列表通常没有 supplierId，不传时由服务端选默认供应商")
    public Mono<String> socialAccountDetail(
            @McpToolParam(description = "公众号 ID", required = true) String id,
            @McpToolParam(description = "供应商 ID，可省略", required = false) String supplierId) {
        return execute("social-account-detail", Map.of("id", id), () -> client.socialAccountDetail(id, supplierId));
    }

    @McpTool(name = "social-subscribe-list", description = "已订阅公众号列表（SaaS）")
    public Mono<String> socialSubscribeList(
            @McpToolParam(description = "为 true 时只返回星标公众号", required = false) Boolean starOnly) {
        return execute("social-subscribe-list", Map.of(), () -> client.socialSubscribeList(starOnly));
    }

    @McpTool(name = "saas-social-article-list", description = "社媒文章列表（SaaS）。先取实时文章 ID")
    public Mono<String> socialArticleList(
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页条数，默认 10，最大 100", required = false) Integer pageSize,
            @McpToolParam(description = "搜索词", required = false) String word,
            @McpToolParam(description = "行业编码，逗号分隔", required = false) String industry,
            @McpToolParam(description = "股票代码，逗号分隔", required = false) String stock,
            @McpToolParam(description = "机构编码，逗号分隔", required = false) String institution,
            @McpToolParam(description = "开始日期 YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "结束日期 YYYY-MM-DD", required = false) String endDate,
            @McpToolParam(description = "来源名称", required = false) String sourceName,
            @McpToolParam(description = "业务类型：1 券商公众号，2 产业研究，3 公司官方", required = false) Integer psnWrite,
            @McpToolParam(description = "是否排除正文。当前服务端可能仍返回全文", required = false) Boolean excludeContent) {
        return execute("saas-social-article-list", Map.of("word", word == null ? "" : word),
                () -> client.socialArticleList(
                        pageNum, pageSize, word, industry, stock, institution, startDate, endDate, sourceName, psnWrite, excludeContent));
    }

    @McpTool(name = "saas-social-article-detail", description = "社媒文章详情（SaaS）。优先阅读 markdown。supplierId 可省略")
    public Mono<String> socialArticleDetail(
            @McpToolParam(description = "文章 ID", required = true) String id,
            @McpToolParam(description = "供应商 ID，可省略", required = false) String supplierId) {
        return execute("saas-social-article-detail", Map.of("id", id), () -> client.socialArticleDetail(id, supplierId));
    }

    @McpTool(name = "social-subscribe", description = "订阅公众号。写操作，调用前须已得到用户对具体账号的明确同意")
    public Mono<String> socialSubscribe(
            @McpToolParam(description = "公众号 ID，逗号分隔", required = true) String ids) {
        return execute("social-subscribe", Map.of("ids", ids), () -> client.socialSubscribe(ids));
    }

    @McpTool(name = "social-unsubscribe", description = "取消订阅公众号。写操作，调用前须已得到用户明确同意")
    public Mono<String> socialUnsubscribe(
            @McpToolParam(description = "公众号 ID，逗号分隔", required = true) String ids) {
        return execute("social-unsubscribe", Map.of("ids", ids), () -> client.socialUnsubscribe(ids));
    }

    @McpTool(name = "recording-submit-url", description = "用音视频链接创建录音转记任务。返回 true 而不是任务 ID，之后用 recording-query 或 recording-newest 查找")
    public Mono<String> recordingSubmitUrl(
            @McpToolParam(description = "音视频链接", required = true) String url,
            @McpToolParam(description = "是否需要翻译", required = false) Boolean needTranslate,
            @McpToolParam(description = "目标语言", required = false) String targetLanguage,
            @McpToolParam(description = "源语言", required = false) String sourceLanguage,
            @McpToolParam(description = "ASR 版本", required = false) Integer asrVersion) {
        return execute("recording-submit-url", Map.of("url", url),
                () -> client.recordingSubmitUrl(url, needTranslate, targetLanguage, sourceLanguage, asrVersion));
    }

    @McpTool(name = "recording-submit-file", description = "用已上传的 fileId 创建录音转记任务。本工具不接收本地文件")
    public Mono<String> recordingSubmitFile(
            @McpToolParam(description = "文件名", required = true) String uploadFileName,
            @McpToolParam(description = "上传接口返回的 fileId", required = true) Integer fileId,
            @McpToolParam(description = "语言类型，如 10", required = true) Integer languageType,
            @McpToolParam(description = "文件类型，如 10", required = true) Integer fileType,
            @McpToolParam(description = "文件 URL", required = false) String uploadFileUrl,
            @McpToolParam(description = "源语言", required = false) String sourceLanguage,
            @McpToolParam(description = "ASR 版本", required = false) Integer asrVersion) {
        return execute("recording-submit-file", Map.of("fileId", fileId),
                () -> client.recordingSubmitFile(
                        uploadFileName, fileId, languageType, fileType, uploadFileUrl, sourceLanguage, asrVersion));
    }

    @McpTool(name = "recording-query", description = "查询录音转记任务。status=1 表示处理完成，之后才能下载")
    public Mono<String> recordingQuery(
            @McpToolParam(description = "文件名", required = false) String uploadFileName,
            @McpToolParam(description = "任务状态", required = false) Integer status,
            @McpToolParam(description = "记录 ID", required = false) String recordId,
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页条数，默认 10", required = false) Integer pageSize) {
        return execute("recording-query", Map.of(),
                () -> client.recordingQuery(uploadFileName, status, recordId, pageNum, pageSize));
    }

    @McpTool(name = "recording-newest", description = "查询最新一条录音转记任务")
    public Mono<String> recordingNewest() {
        return execute("recording-newest", Map.of(), client::recordingNewest);
    }

    @McpTool(name = "recording-detail", description = "录音转记任务详情")
    public Mono<String> recordingDetail(
            @McpToolParam(description = "任务 ID", required = true) String taskId) {
        return execute("recording-detail", Map.of("taskId", taskId), () -> client.recordingDetail(taskId));
    }

    @McpTool(name = "recording-download", description = "下载录音转记最终产物 zip（含 AI 纪要和逐字稿）。任务 status=1 后调用。成功返回 Base64")
    public Mono<String> recordingDownload(
            @McpToolParam(description = "任务 ID", required = true) String taskId) {
        return execute("recording-download", Map.of("taskId", taskId), () -> client.recordingDownload(taskId));
    }

    @McpTool(name = "meeting-booking-list", description = "预约会议列表。仅 SaaS 应用有数据。scope：my 或 organization")
    public Mono<String> meetingBookingList(
            @McpToolParam(description = "范围：my（默认）或 organization", required = false) String scope,
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize,
            @McpToolParam(description = "状态，逗号分隔：success / fail", required = false) String status,
            @McpToolParam(description = "标题关键词", required = false) String keyword,
            @McpToolParam(description = "会议时间起 YYYY-MM-DD", required = false) String meetingTimeFrom,
            @McpToolParam(description = "会议时间止 YYYY-MM-DD", required = false) String meetingTimeTo,
            @McpToolParam(description = "预约时间起 YYYY-MM-DD", required = false) String reservedTimeFrom,
            @McpToolParam(description = "预约时间止 YYYY-MM-DD", required = false) String reservedTimeTo,
            @McpToolParam(description = "行业标签，逗号分隔", required = false) String industryTag,
            @McpToolParam(description = "机构 code，逗号分隔", required = false) String organizations,
            @McpToolParam(description = "市场标签，逗号分隔：A / HK / US", required = false) String marketTag) {
        String resolvedScope = resolveEnum(scope, BOOKING_SCOPES, "my");
        if (resolvedScope == null) {
            return Mono.just("scope 只支持 my 或 organization。");
        }
        return execute("meeting-booking-list", Map.of("scope", resolvedScope),
                () -> client.meetingBookingList(
                        page, pageSize, resolvedScope, status, keyword, meetingTimeFrom, meetingTimeTo,
                        reservedTimeFrom, reservedTimeTo, industryTag, organizations, marketTag));
    }

    @McpTool(name = "meeting-booking-delete", description = "删除预约会议。破坏性操作，必须先得到用户对具体 msgId 的明确同意，再传 confirm=yes")
    public Mono<String> meetingBookingDelete(
            @McpToolParam(description = "消息 ID", required = true) String msgId,
            @McpToolParam(description = "范围，默认 my", required = false) String scope,
            @McpToolParam(description = "用户已明确同意时传 yes", required = true) String confirm) {
        if (!confirmed(confirm)) {
            return Mono.just("删除预约前请先向用户确认具体记录，同意后再传 confirm=yes。");
        }
        return execute("meeting-booking-delete", Map.of("msgId", msgId), () -> client.meetingBookingDelete(msgId, scope));
    }

    @McpTool(name = "meeting-booking-generated-list", description = "已生成的预约会议列表。用返回的 summaryId 和 availableNoteTypeList 再查纪要")
    public Mono<String> meetingBookingGeneratedList(
            @McpToolParam(description = "范围：my（默认）/ organization / shared_with_me", required = false) String scope,
            @McpToolParam(description = "页码，默认 1", required = false) Integer page,
            @McpToolParam(description = "每页条数，默认 20", required = false) Integer pageSize,
            @McpToolParam(description = "标题关键词", required = false) String keyword,
            @McpToolParam(description = "个股标签，逗号分隔", required = false) String stockTag,
            @McpToolParam(description = "内容类型，逗号分隔：company_communication/performance_meeting/expert_communication/company_analysis/industry_analysis/conference/fund_manager_view", required = false) String contentTypeTag,
            @McpToolParam(description = "是否有 ASR 纪要", required = false) Boolean hasAsrNote,
            @McpToolParam(description = "是否有 AI 纪要", required = false) Boolean hasAiNote) {
        String resolvedScope = resolveEnum(scope, GENERATED_SCOPES, "my");
        if (resolvedScope == null) {
            return Mono.just("scope 只支持 my、organization 或 shared_with_me。");
        }
        return execute("meeting-booking-generated-list", Map.of("scope", resolvedScope),
                () -> client.meetingBookingGeneratedList(
                        page, pageSize, resolvedScope, keyword, stockTag, contentTypeTag, hasAsrNote, hasAiNote));
    }

    @McpTool(name = "meeting-booking-summary-detail", description = "预约会议纪要详情。noteType 必须在该记录的 availableNoteTypeList 内。格式固定 markdown")
    public Mono<String> meetingBookingSummaryDetail(
            @McpToolParam(description = "纪要 ID，来自 generated-list 的 summaryId", required = true) String summaryId,
            @McpToolParam(description = "纪要类型：ai_note 或 asr_note", required = true) String noteType) {
        String note = resolveEnum(noteType, NOTE_TYPES, null);
        if (note == null) {
            return Mono.just("noteType 只支持 ai_note 或 asr_note。");
        }
        return execute("meeting-booking-summary-detail", Map.of("summaryId", summaryId, "noteType", note),
                () -> client.meetingBookingSummaryDetail(summaryId, note));
    }

    @McpTool(name = "saas-points-account", description = "查询当前 SaaS 用户研值账户。只读，不能指定或切换 UID，不支持充值或改余额")
    public Mono<String> saasPointsAccount() {
        return execute("saas-points-account", Map.of(), client::saasPointsAccount);
    }

    @McpTool(name = "saas-points-flows", description = "分页查询当前 SaaS 用户研值流水。只读。汇总必须按 totalPageNum 翻完全部页再求和。过期流水的 direction 可能仍是 EXPENSE，typeDesc 含过期/失效/作废的应单列、不要算进消费。手机号和邮箱已脱敏")
    public Mono<String> saasPointsFlows(
            @McpToolParam(description = "页码，从 1 开始", required = true) Integer pageNum,
            @McpToolParam(description = "每页条数，1 到 100。汇总时建议 100", required = true) Integer pageSize,
            @McpToolParam(description = "方向，逗号分隔：INCOME / EXPENSE / INVALID。不传表示不限制", required = false) String direction,
            @McpToolParam(description = "开始时间，yyyy-MM-dd HH:mm:ss、yyyy-MM-ddTHH:mm:ss 或 yyyy-MM-dd", required = false) String startTime,
            @McpToolParam(description = "结束时间", required = false) String endTime) {
        if (pageNum == null || pageNum < 1) {
            return Mono.just("pageNum 必须从 1 开始。");
        }
        if (pageSize == null || pageSize < 1 || pageSize > 100) {
            return Mono.just("pageSize 必须在 1 到 100 之间。");
        }
        String resolvedDirection = normalizeCsvEnum(direction, POINT_DIRECTIONS);
        if (resolvedDirection == null) {
            return Mono.just("direction 只支持 INCOME、EXPENSE 或 INVALID。");
        }
        return execute("saas-points-flows", Map.of("pageNum", pageNum, "pageSize", pageSize),
                () -> client.saasPointsFlows(pageNum, pageSize, resolvedDirection, startTime, endTime));
    }

    @McpTool(name = "a2a-skill-list", description = "查询 PaiWork 可用技能。scopes 必填：public、user，或两者逗号分隔。public 忽略名称和标签过滤；name/tags/labels/sortBy 只对 user 生效")
    public Mono<String> a2aSkillList(
            @McpToolParam(description = "目录范围，必填：public、user，可逗号分隔同时传", required = true) String scopes,
            @McpToolParam(description = "页码，默认 1", required = false) Integer pageNum,
            @McpToolParam(description = "每页条数，默认 10", required = false) Integer pageSize,
            @McpToolParam(description = "名称包含匹配，仅 user 分块", required = false) String name,
            @McpToolParam(description = "排序：invokeCount（默认）或 publishTime，仅 user 分块", required = false) String sortBy,
            @McpToolParam(description = "标签精确匹配，逗号分隔，仅 user 分块", required = false) String tags,
            @McpToolParam(description = "场景分类编号，逗号分隔整数，仅 user 分块", required = false) String labels) {
        String resolvedScopes = normalizeScopeList(scopes);
        if (resolvedScopes == null) {
            return Mono.just("scopes 必填，只支持 public 和 user，且不能重复。");
        }
        String resolvedSort = resolveEnum(sortBy, A2A_SORTS, "");
        if (resolvedSort == null) {
            return Mono.just("sortBy 只支持 invokeCount 或 publishTime。");
        }
        if (labels != null && !labels.isBlank() && !labels.matches("\\s*\\d+\\s*(,\\s*\\d+\\s*)*")) {
            return Mono.just("labels 必须是逗号分隔的整数。");
        }
        return execute("a2a-skill-list", Map.of("scopes", resolvedScopes),
                () -> client.a2aSkillList(resolvedScopes, pageNum, pageSize, name, resolvedSort, tags, labels));
    }

    @McpTool(name = "a2a-skill-enable", description = "开启或关闭当前用户的 PaiWork 技能。写操作，调用前须已得到用户对技能和开/关动作的明确同意。enable：1 开启，0 关闭")
    public Mono<String> a2aSkillEnable(
            @McpToolParam(description = "技能 ID，如 plaza_88", required = true) String skillId,
            @McpToolParam(description = "1 开启，0 关闭", required = true) Integer enable) {
        if (enable == null || (enable != 0 && enable != 1)) {
            return Mono.just("enable 只支持 1（开启）或 0（关闭）。");
        }
        if (skillId == null || skillId.isBlank()) {
            return Mono.just("skillId 不能为空。");
        }
        return execute("a2a-skill-enable", Map.of("skillId", skillId, "enable", enable),
                () -> client.a2aSkillEnable(skillId, enable));
    }

    @McpTool(name = "a2a-task-send", description = "提交 PaiWork 任务，默认异步受理并立即返回 taskId、contextId、messageId。检索、总结、问答等非明确下载请求优先用本工具。不传 modelLevel 时走平台默认 Lite。不传 skillIds 时由后台自动路由")
    public Mono<String> a2aTaskSend(
            @McpToolParam(description = "任务文本，必填，最多 100000 字", required = true) String text,
            @McpToolParam(description = "技能 ID，逗号分隔，最多随文件一起使用。不传则自动路由", required = false) String skillIds,
            @McpToolParam(description = "已完成上传的文件 ID，逗号分隔，最多 10 个", required = false) String fileIds,
            @McpToolParam(description = "模型档位：1 Lite、3 Ultra、4 Frontier。不传使用平台默认 Lite", required = false) Integer modelLevel,
            @McpToolParam(description = "任务模式：workAgent（默认）/ daAgent / docSearcher", required = false) String taskMode,
            @McpToolParam(description = "消息 ID，最长 200。不传由服务端生成", required = false) String messageId,
            @McpToolParam(description = "会话 contextId，同会话多轮时传入", required = false) String contextId,
            @McpToolParam(description = "续轮时传入原 taskId", required = false) String taskId,
            @McpToolParam(description = "是否立即返回。默认 true。传 false 会等待终态", required = false) Boolean returnImmediately,
            @McpToolParam(description = "历史长度，0 到 100", required = false) Integer historyLength) {
        String error = a2aSendError(text, fileIds, modelLevel, taskMode, messageId, contextId, taskId, historyLength);
        if (error != null) {
            return Mono.just(error);
        }
        return execute("a2a-task-send", Map.of("text", text),
                () -> client.a2aTaskSend(
                        text, messageId, contextId, taskId, skillIds, fileIds, modelLevel, taskMode, returnImmediately, historyLength));
    }

    @McpTool(name = "a2a-task-get", description = "查询 PaiWork 任务。终态为 COMPLETED、FAILED、CANCELED、REJECTED。建议间隔数秒再查")
    public Mono<String> a2aTaskGet(
            @McpToolParam(description = "任务 ID", required = true) String taskId,
            @McpToolParam(description = "消息 ID", required = false) String messageId,
            @McpToolParam(description = "历史长度，0 到 100", required = false) Integer historyLength) {
        if (historyLength != null && (historyLength < 0 || historyLength > 100)) {
            return Mono.just("historyLength 必须在 0 到 100 之间。");
        }
        return execute("a2a-task-get", Map.of("taskId", taskId), () -> client.a2aTaskGet(taskId, messageId, historyLength));
    }

    @McpTool(name = "a2a-download-info", description = "获取 PaiWork 产物下载信息。downloadUrl 约 5 分钟有效，过期需重新获取")
    public Mono<String> a2aDownloadInfo(
            @McpToolParam(description = "消息 ID", required = true) String messageId,
            @McpToolParam(description = "产物文件 ID", required = true) String fileId) {
        return execute("a2a-download-info", Map.of("messageId", messageId, "fileId", fileId),
                () -> client.a2aDownloadInfo(messageId, fileId));
    }

    @McpTool(name = "a2a-download", description = "按 download-info 返回的 downloadUrl 下载 PaiWork 文件。不要直接访问该 URL。成功返回 Base64")
    public Mono<String> a2aDownload(
            @McpToolParam(description = "消息 ID", required = true) String messageId,
            @McpToolParam(description = "download-info 返回的 downloadUrl", required = true) String downloadUrl) {
        return execute("a2a-download", Map.of("messageId", messageId), () -> client.a2aDownload(messageId, downloadUrl));
    }

    static String resolveEnum(String value, Set<String> allowed, String whenBlank) {
        if (value == null || value.isBlank()) {
            return whenBlank;
        }
        String normalized = value.trim();
        if (allowed.contains(normalized)) {
            return normalized;
        }
        String lower = normalized.toLowerCase(Locale.ROOT);
        for (String item : allowed) {
            if (item.equalsIgnoreCase(lower) || item.toLowerCase(Locale.ROOT).equals(lower)) {
                return item;
            }
        }
        return null;
    }

    static String normalizeCsvEnum(String csv, Set<String> allowed) {
        if (csv == null || csv.isBlank()) {
            return "";
        }
        List<String> items = new java.util.ArrayList<>();
        for (String part : csv.split(",")) {
            String resolved = resolveEnum(part, allowed, null);
            if (resolved == null) {
                return null;
            }
            items.add(resolved);
        }
        return String.join(",", items);
    }

    static String resolveMeetingMarket(String meetingMarketType) {
        if (meetingMarketType == null || meetingMarketType.isBlank() || meetingMarketType.contains(",")) {
            return null;
        }
        return resolveEnum(meetingMarketType.trim().toUpperCase(Locale.ROOT), MEETING_MARKETS, null);
    }

    static boolean confirmed(String confirm) {
        return confirm != null && "yes".equalsIgnoreCase(confirm.trim());
    }

    static String normalizeScopeList(String scopes) {
        if (scopes == null || scopes.isBlank()) {
            return null;
        }
        List<String> items = new java.util.ArrayList<>();
        for (String part : scopes.split(",")) {
            String resolved = resolveEnum(part, A2A_SCOPES, null);
            if (resolved == null || items.contains(resolved)) {
                return null;
            }
            items.add(resolved);
        }
        return String.join(",", items);
    }

    static String a2aSendError(String text,
                               String fileIds,
                               Integer modelLevel,
                               String taskMode,
                               String messageId,
                               String contextId,
                               String taskId,
                               Integer historyLength) {
        if (text == null || text.isBlank()) {
            return "text 不能为空。";
        }
        if (text.length() > 100000) {
            return "text 最多 100000 个字符。";
        }
        if (fileIds != null && !fileIds.isBlank()) {
            int count = 0;
            for (String part : fileIds.split(",")) {
                if (!part.isBlank()) {
                    count++;
                }
            }
            if (count > 10) {
                return "fileIds 单次最多 10 个。";
            }
        }
        if (modelLevel != null && !A2A_MODEL_LEVELS.contains(modelLevel)) {
            return "modelLevel 只支持 1、3 或 4。";
        }
        if (taskMode != null && !taskMode.isBlank() && !A2A_TASK_MODES.contains(taskMode.trim())) {
            return "taskMode 只支持 workAgent、daAgent 或 docSearcher。";
        }
        if (tooLong(messageId) || tooLong(contextId) || tooLong(taskId)) {
            return "messageId、contextId、taskId 每个最长 200 个字符。";
        }
        if (historyLength != null && (historyLength < 0 || historyLength > 100)) {
            return "historyLength 必须在 0 到 100 之间。";
        }
        return null;
    }

    private static boolean tooLong(String value) {
        return value != null && value.length() > 200;
    }

    private Mono<String> execute(String toolName, Map<String, Object> params, Supplier<Mono<String>> action) {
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
