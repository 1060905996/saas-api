package cn.rabyte.alpha.open.api.service.v2.client;

import cn.rabyte.alpha.open.api.service.v2.config.OpenApiProperties;
import cn.rabyte.alpha.open.api.service.v2.security.McpRequestContext;
import cn.rabyte.alpha.open.api.service.v2.support.McpLogHelper;
import cn.rabyte.alpha.open.api.service.v2.support.ResponseBodyCollector;
import cn.rabyte.alpha.open.api.service.v2.support.ResponseBodyTooLargeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectWriter;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class OpenApiClient {

    private static final Logger log = LoggerFactory.getLogger(OpenApiClient.class);

    private static final String STAGE = "OpenAPI";

    private static final String PAIPAI_PREFIX = "/open-api/v1/paipai";

    private static final String AUTH_PREFIX = "/open-api/v1/sync/auth";

    private static final String DATA_PREFIX = "/open-api/v1/data";

    private static final String INDUSTRY_CHAIN_PREFIX = DATA_PREFIX + "/industry-chain";

    private static final String RESEARCH_CALENDAR_PREFIX = DATA_PREFIX + "/research-calendar";

    private static final String ANN_PREFIX = "/open-api/v1/announcement";

    private static final String REPORT_PREFIX = "/open-api/v1/report";

    private static final String COMMENT_PREFIX = "/open-api/v1/comments";

    private static final String BLUEBOOK_PREFIX = "/open-api/v1/blue/books";

    private static final String SOCIAL_PREFIX = "/open-api/v1/social/media";

    private static final String SUMMARY_PREFIX = "/open-api/v1/summary";

    private static final String HOT_STOCKS_PREFIX = "/open-api/v1/hot/stocks";

    private static final String POINTS_LOG_PATH = "/open-api/v1/points/inst/log/list";

    private static final String PARSING_DOWNLOAD_PATH = "/open-api/v1/common/parsing/download-inst";

    private static final String AGENT_ADD_PATH = PAIPAI_PREFIX + "/stock/agent/template/add";

    private static final String AGENT_STATUS_PATH = PAIPAI_PREFIX + "/stock/agent/template/status";

    private static final String DEEPTASK_REPORT_ASYNC_PATH = PAIPAI_PREFIX + "/deeptask-report/async";

    private static final String DEEPTASK_REPORT_STATUS_PATH = PAIPAI_PREFIX + "/deeptask-report/status";

    private static final String SLIDES_GENERATE_PPT_PATH = PAIPAI_PREFIX + "/slides/generate-ppt-inst";

    private static final String A2A_INST_PREFIX = "/open-api/v1/a2a";

    private static final String SLIDES_PPT_STATUS_PATH = PAIPAI_PREFIX + "/slides/generate-ppt-status-inst";

    private final WebClient webClient;

    private final OpenApiProperties openApiProperties;

    private final ObjectMapper objectMapper;

    private final ObjectWriter prettyWriter;

    public OpenApiClient(WebClient openApiWebClient,
                         OpenApiProperties openApiProperties,
                         ObjectMapper objectMapper) {
        this.webClient = openApiWebClient;
        this.openApiProperties = openApiProperties;
        this.objectMapper = objectMapper;
        this.prettyWriter = objectMapper.writerWithDefaultPrettyPrinter();
    }

    public Mono<String> hello() {
        return postForJson("hello", AUTH_PREFIX + "/hello", Map.of())
                .map(body -> formatJsonDataResponse("hello", body, "健康检查"));
    }

    public Mono<String> qaText(String question,
                               List<String> context,
                               String mode,
                               Boolean isWebSearch,
                               Boolean isDeepReasoning,
                               String requestSelectStartTime,
                               String requestSelectEndTime) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("question", question);
        body.put("isStream", true);
        body.put("isAutoRoute", false);
        body.put("isWebSearch", Boolean.TRUE.equals(isWebSearch));
        body.put("isDeepReasoning", Boolean.TRUE.equals(isDeepReasoning));
        putIfNotBlank(body, "mode", mode);
        if (context != null && !context.isEmpty()) {
            body.put("context", context);
        }
        putIfNotBlank(body, "requestSelectStartTime", requestSelectStartTime);
        putIfNotBlank(body, "requestSelectEndTime", requestSelectEndTime);
        return postForSseEvents("qa-text", PAIPAI_PREFIX + "/qa-text", body);
    }

    public Mono<String> recallKnowledge(String query,
                                        String type,
                                        Boolean noCutoff,
                                        String startTime,
                                        String endTime) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("query", query);
        body.put("recallType", type != null && !type.isBlank() ? splitCommaSeparated(type) : List.of());
        body.put("isCutOff", noCutoff == null || !noCutoff);
        putIfNotBlank(body, "startTime", startTime);
        putIfNotBlank(body, "endTime", endTime);
        return postForJson("recall-knowledge", PAIPAI_PREFIX + "/recall-data", body)
                .map(responseBody -> formatJsonDataResponse("recall-knowledge", responseBody, "投研知识检索结果"));
    }

    public Mono<String> stockReport(String code) {
        Map<String, Object> body = Map.of("code", code);
        return postForJson("stock-report", PAIPAI_PREFIX + "/stock/report", body)
                .map(responseBody -> formatJsonDataResponse("stock-report", responseBody, "股票公告列表"));
    }

    public Mono<String> watchlist() {
        return postForJson("watchlist", AUTH_PREFIX + "/stock-follow/list", Map.of())
                .map(responseBody -> formatJsonDataResponse("watchlist", responseBody, "自选股列表"));
    }

    /**
     * 查询申万一级行业列表。
     */
    public Mono<String> swIndustryList() {
        return getForJson("sw-industry-list", DATA_PREFIX + "/industry/sw/list")
                .map(responseBody -> formatJsonDataResponse("sw-industry-list", responseBody, "申万一级行业列表"));
    }

    /**
     * 机构版：金融数据自然语言查询（个股财务/行情/指数/基金/债券等）。
     */
    public Mono<String> daQueryInst(String question) {
        Map<String, Object> body = Map.of("question", question);
        return postForJson("da-query-inst", PAIPAI_PREFIX + "/da-query-inst", body)
                .map(responseBody -> formatJsonDataResponse("da-query-inst", responseBody, "金融数据自然语言查询结果"));
    }

    /**
     * 机构版：金融文档自然语言查询（研报、点评、会议纪要等）。
     */
    public Mono<String> docSearchInst(String question, Boolean needSourceData) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("question", question);
        body.put("needSourceData", Boolean.TRUE.equals(needSourceData));
        return postForJson("doc-search-inst", PAIPAI_PREFIX + "/doc-search-inst", body)
                .map(responseBody -> formatJsonDataResponse("doc-search-inst", responseBody, "金融文档自然语言查询结果"));
    }

    public Mono<String> announcementList(Integer pageNum,
                                         Integer pageSize,
                                         String keyword,
                                         String endDateFrom,
                                         String endDateTo,
                                         String publishFrom,
                                         String publishTo,
                                         String industryCode,
                                         String industryName,
                                         String stockCode,
                                         String stockName,
                                         String market,
                                         String announcementTypeCode,
                                         String announcementType,
                                         String sortBy,
                                         String sortOrder) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("pageNum", pageNum != null ? pageNum : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putIfNotBlank(body, "keyword", keyword);
        putIfNotBlank(body, "endDateFrom", endDateFrom);
        putIfNotBlank(body, "endDateTo", endDateTo);
        putIfNotBlank(body, "publishFrom", publishFrom);
        putIfNotBlank(body, "publishTo", publishTo);
        putCsv(body, "industryCode", industryCode);
        putCsv(body, "industryName", industryName);
        putCsv(body, "stockCode", stockCode);
        putCsv(body, "stockName", stockName);
        putCsv(body, "market", market);
        putCsv(body, "announcementTypeCode", announcementTypeCode);
        putCsv(body, "announcementType", announcementType);
        putIfNotBlank(body, "sortBy", sortBy);
        putIfNotBlank(body, "sortOrder", sortOrder);
        return postForJson("announcement-list", ANN_PREFIX + "/list-inst", body)
                .map(responseBody -> formatJsonDataResponse("announcement-list", responseBody, "公告列表"));
    }

    public Mono<String> announcementSegmentList(String announcementId,
                                                String keyword,
                                                Integer pageNum,
                                                Integer pageSize) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", announcementId);
        body.put("pageNum", pageNum != null ? pageNum : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putIfNotBlank(body, "keyword", keyword);
        return postForJson("announcement-segment-list", ANN_PREFIX + "/segment/list-inst", body)
                .map(responseBody -> formatJsonDataResponse("announcement-segment-list", responseBody, "公告全文分段"));
    }

    public Mono<String> announcementParsingDownload(String announcementId, String downloadType) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("documentId", announcementId);
        body.put("documentType", "announcement");
        body.put("downloadType", downloadType);
        return postForJson("announcement-parsing-download", PARSING_DOWNLOAD_PATH, body)
                .map(responseBody -> formatDownloadResponse(responseBody, downloadType));
    }

    public Mono<String> announcementPdfDownload(String announcementId) {
        Map<String, Object> body = Map.of("id", announcementId);
        return postForBytes("announcement-pdf-download", ANN_PREFIX + "/pdf/download-inst", body)
                .map(this::formatAnnouncementPdfDownload);
    }

    public Mono<String> researchReportList(Integer page,
                                           Integer pageSize,
                                           String reportScope,
                                           String keyword,
                                           String startDate,
                                           String endDate,
                                           String reportType,
                                           String reportFeature,
                                           String industryCode,
                                           String industryName,
                                           String stockCombSymbol,
                                           String stockName,
                                           String institutionCode,
                                           String institutionName,
                                           String countryRegion,
                                           String language,
                                           String pageCountRange) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("page", page != null ? page : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putIfNotBlank(body, "reportScope", reportScope);
        putIfNotBlank(body, "keyword", keyword);
        putIfNotBlank(body, "startDate", startDate);
        putIfNotBlank(body, "endDate", endDate);
        putCsv(body, "reportType", reportType);
        putCsv(body, "reportFeature", reportFeature);
        putCsv(body, "industryCode", industryCode);
        putCsv(body, "industryName", industryName);
        putCsv(body, "stockCombSymbol", stockCombSymbol);
        putCsv(body, "stockName", stockName);
        putCsv(body, "institutionCode", institutionCode);
        putCsv(body, "institutionName", institutionName);
        putCsv(body, "countryRegion", countryRegion);
        putCsv(body, "language", language);
        putIfNotBlank(body, "pageCountRange", pageCountRange);
        return postForJson("research-report-list", REPORT_PREFIX + "/list-inst", body)
                .map(responseBody -> formatJsonDataResponse("research-report-list", responseBody, "机构研报列表"));
    }

    public Mono<String> researchReportDetail(String reportId, String webDetailLink) {
        Map<String, Object> body = new LinkedHashMap<>();
        putIfNotBlank(body, "reportId", reportId);
        putIfNotBlank(body, "webDetailLink", webDetailLink);
        return postForJson("research-report-detail", REPORT_PREFIX + "/detail-inst", body)
                .map(responseBody -> formatJsonDataResponse("research-report-detail", responseBody, "机构研报详情"));
    }

    public Mono<String> researchReportPdfDownload(String reportId) {
        Map<String, Object> body = Map.of("reportId", reportId);
        return postForBytes("research-report-pdf-download", REPORT_PREFIX + "/pdf/download-inst", body)
                .map(this::formatResearchReportPdfDownload);
    }

    public Mono<String> researchReportParsingDownload(String reportId, String downloadType, String by) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("documentId", reportId);
        body.put("documentType", "report");
        body.put("downloadType", downloadType);
        boolean byUser = "user".equals(by);
        String path = byUser
                ? REPORT_PREFIX + "/parsing/download-inst"
                : REPORT_PREFIX + "/parsing/download-organization";
        if ("zip".equals(downloadType)) {
            return postForBytes("research-report-parsing-download", path, body)
                    .map(this::formatResearchReportZipDownload);
        }
        return postForJson("research-report-parsing-download", path, body)
                .map(responseBody -> formatResearchReportTextDownload(responseBody, downloadType));
    }

    public Mono<String> industryChainThemeSearch(Integer page,
                                                 Integer pageSize,
                                                 String keyword,
                                                 String swIndustryName,
                                                 Boolean selectedOnly) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("page", page != null ? page : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putIfNotBlank(body, "keyword", keyword);
        putIfNotBlank(body, "swIndustryName", swIndustryName);
        putIfTrue(body, "ifSelectedOnly", selectedOnly);
        return postForJson("industry-chain-theme-search", INDUSTRY_CHAIN_PREFIX + "/theme/search-inst", body)
                .map(responseBody -> formatJsonDataResponse("industry-chain-theme-search", responseBody, "题材列表"));
    }

    public Mono<String> industryChainThemeDetail(String themeHcode, String themeName) {
        Map<String, Object> body = new LinkedHashMap<>();
        putIfNotBlank(body, "themeHcode", themeHcode);
        putIfNotBlank(body, "themeName", themeName);
        return postForJson("industry-chain-theme-detail", INDUSTRY_CHAIN_PREFIX + "/theme/detail-inst", body)
                .map(responseBody -> formatJsonDataResponse("industry-chain-theme-detail", responseBody, "题材详情"));
    }

    public Mono<String> industryChainThemeQuote(String themeHcode,
                                                String indexCode,
                                                String startDate,
                                                String endDate,
                                                Boolean tradingDayOnly) {
        Map<String, Object> body = new LinkedHashMap<>();
        putIfNotBlank(body, "themeHcode", themeHcode);
        putIfNotBlank(body, "indexCode", indexCode);
        putIfNotBlank(body, "startDate", startDate);
        putIfNotBlank(body, "endDate", endDate);
        putIfTrue(body, "tradingDayOnly", tradingDayOnly);
        return postForJson("industry-chain-theme-quote", INDUSTRY_CHAIN_PREFIX + "/theme/quote-inst", body)
                .map(responseBody -> formatJsonDataResponse("industry-chain-theme-quote", responseBody, "题材行情序列"));
    }

    public Mono<String> industryChainThemeConstituents(String themeHcode, String themeName, Integer minStarNum) {
        Map<String, Object> body = new LinkedHashMap<>();
        putIfNotBlank(body, "themeHcode", themeHcode);
        putIfNotBlank(body, "themeName", themeName);
        if (minStarNum != null) {
            body.put("minStarNum", minStarNum);
        }
        return postForJson("industry-chain-theme-constituents", INDUSTRY_CHAIN_PREFIX + "/theme/constituents-inst", body)
                .map(responseBody -> formatJsonDataResponse(
                        "industry-chain-theme-constituents", responseBody, "题材成分股明细"));
    }

    public Mono<String> industryChainStockThemes(String stockCode) {
        Map<String, Object> body = Map.of("stockCode", stockCode);
        return postForJson("industry-chain-stock-themes", INDUSTRY_CHAIN_PREFIX + "/stock/themes-inst", body)
                .map(responseBody -> formatJsonDataResponse("industry-chain-stock-themes", responseBody, "股票所属题材"));
    }

    public Mono<String> brokerageCommentaryList(Integer page,
                                                Integer pageSize,
                                                String commentScope,
                                                String keyword,
                                                String startDate,
                                                String endDate,
                                                String industryCode,
                                                String industryName,
                                                String subjectCode,
                                                String subjectName,
                                                String stockCombSymbol,
                                                String stockName,
                                                String analystName,
                                                String analystCode) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("page", page != null ? page : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putIfNotBlank(body, "commentScope", commentScope);
        putIfNotBlank(body, "keyword", keyword);
        putIfNotBlank(body, "startDate", startDate);
        putIfNotBlank(body, "endDate", endDate);
        putCsv(body, "industryCode", industryCode);
        putCsv(body, "industryName", industryName);
        putCsv(body, "subjectCode", subjectCode);
        putCsv(body, "subjectName", subjectName);
        putCsv(body, "stockCombSymbol", stockCombSymbol);
        putCsv(body, "stockName", stockName);
        putCsv(body, "analystName", analystName);
        putCsv(body, "analystCode", analystCode);
        return postForJson("brokerage-commentary-list", COMMENT_PREFIX + "/list-inst", body)
                .map(responseBody -> formatJsonDataResponse("brokerage-commentary-list", responseBody, "机构点评列表"));
    }

    public Mono<String> brokerageCommentaryDetail(String commentId) {
        Map<String, Object> body = Map.of("commentId", splitCommaSeparated(commentId));
        return postForJson("brokerage-commentary-detail", COMMENT_PREFIX + "/detail-inst", body)
                .map(responseBody -> formatJsonDataResponse("brokerage-commentary-detail", responseBody, "机构点评详情"));
    }

    public Mono<String> brokerageCommentaryEventList(Integer page,
                                                     Integer pageSize,
                                                     String marketScope,
                                                     String eventType,
                                                     String stockCombSymbol,
                                                     String startDate,
                                                     String endDate) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("page", page != null ? page : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putIfNotBlank(body, "marketScope", marketScope);
        putCsv(body, "eventType", eventType);
        putCsv(body, "stockCombSymbol", stockCombSymbol);
        putIfNotBlank(body, "startDate", startDate);
        putIfNotBlank(body, "endDate", endDate);
        return postForJson("brokerage-commentary-event-list", COMMENT_PREFIX + "/event/list-inst", body)
                .map(responseBody -> formatJsonDataResponse("brokerage-commentary-event-list", responseBody, "业绩点评专属列表"));
    }

    public Mono<String> bluebookBatchList(String batchType,
                                          String batchScope,
                                          String startDate,
                                          String endDate,
                                          String keyword,
                                          Integer page,
                                          Integer pageSize) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchType", batchType);
        body.put("batchScope", batchScope);
        body.put("page", page != null ? page : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putIfNotBlank(body, "startDate", startDate);
        putIfNotBlank(body, "endDate", endDate);
        if (keyword != null) {
            body.put("keyword", keyword);
        }
        return postForJson("bluebook-batch-list", BLUEBOOK_PREFIX + "/batch/list-inst", body)
                .map(responseBody -> formatJsonDataResponse("bluebook-batch-list", responseBody, "蓝宝书批次列表"));
    }

    public Mono<String> bluebookTopicList(String batchType,
                                          String batchScope,
                                          String startDate,
                                          String endDate,
                                          String keyword,
                                          String stockComboSymbolTag,
                                          String stockNameTag,
                                          Integer minHeatLevel,
                                          Integer page,
                                          Integer pageSize) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchType", batchType);
        body.put("batchScope", batchScope);
        body.put("page", page != null ? page : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putIfNotBlank(body, "startDate", startDate);
        putIfNotBlank(body, "endDate", endDate);
        if (keyword != null) {
            body.put("keyword", keyword);
        }
        putCsv(body, "stockComboSymbolTag", stockComboSymbolTag);
        putCsv(body, "stockNameTag", stockNameTag);
        if (minHeatLevel != null) {
            body.put("minHeatLevel", minHeatLevel);
        }
        return postForJson("bluebook-topic-list", BLUEBOOK_PREFIX + "/topic/list-inst", body)
                .map(responseBody -> formatJsonDataResponse("bluebook-topic-list", responseBody, "蓝宝书热门话题"));
    }

    public Mono<String> bluebookTopicDetail(Long topicId, String batchScope) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("topicId", topicId);
        body.put("batchScope", batchScope);
        return postForJson("bluebook-topic-detail", BLUEBOOK_PREFIX + "/topic/detail-inst", body)
                .map(responseBody -> formatJsonDataResponse("bluebook-topic-detail", responseBody, "蓝宝书话题详情"));
    }

    public Mono<String> pointsLogList(String updateTime, Long lastId) {
        Map<String, Object> query = new LinkedHashMap<>();
        putIfNotBlank(query, "updateTime", updateTime);
        if (lastId != null) {
            query.put("lastId", lastId);
        }
        return getForJson("points-log-list", POINTS_LOG_PATH, query)
                .map(responseBody -> formatJsonDataResponse("points-log-list", responseBody, "机构积分消费明细"));
    }

    public Mono<String> socialAccountSearch(String word, Integer pageNum, Integer pageSize) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("pageNum", pageNum != null ? pageNum : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putIfNotBlank(body, "word", word);
        return postForJson("social-account-search", SOCIAL_PREFIX + "/account/search-list-inst", body)
                .map(responseBody -> formatJsonDataResponse("social-account-search", responseBody, "社媒公众号列表"));
    }

    public Mono<String> socialArticleList(Integer pageNum,
                                          Integer pageSize,
                                          String word,
                                          String industry,
                                          String stock,
                                          String institution,
                                          String startDate,
                                          String endDate,
                                          String sourceName,
                                          Integer psnWrite,
                                          Boolean excludeContent) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("pageNum", pageNum != null ? pageNum : 1);
        body.put("pageSize", pageSize != null ? pageSize : 10);
        body.put("excludeContent", Boolean.TRUE.equals(excludeContent));
        putIfNotBlank(body, "word", word);
        putCsv(body, "industry", industry);
        putCsv(body, "stock", stock);
        putCsv(body, "institution", institution);
        putIfNotBlank(body, "startDate", startDate);
        putIfNotBlank(body, "endDate", endDate);
        putIfNotBlank(body, "sourceName", sourceName);
        if (psnWrite != null) {
            body.put("psnWrite", psnWrite);
        }
        return postForJson("social-article-list", SOCIAL_PREFIX + "/article/search-list-inst", body)
                .map(responseBody -> formatJsonDataResponse("social-article-list", responseBody, "社媒文章列表"));
    }

    public Mono<String> socialArticleDetail(String articleId, String supplierId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", articleId);
        body.put("supplierId", supplierId != null && !supplierId.isBlank() ? supplierId : "null");
        return postForJson("social-article-detail", SOCIAL_PREFIX + "/article/detail-inst", body)
                .map(responseBody -> formatJsonDataResponse("social-article-detail", responseBody, "社媒文章详情"));
    }

    public Mono<String> meetingMinutesList(String meetingMarketType,
                                           Integer pageNum,
                                           Integer pageSize,
                                           String keyword,
                                           String beginTime,
                                           String endTime,
                                           String meetingTag,
                                           Boolean performanceMeetingOnly,
                                           String industryCode,
                                           String stockSymbol,
                                           String institutionCode,
                                           String durationCategory) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("meetingMarketType", meetingMarketType.trim().toUpperCase());
        body.put("pageNum", pageNum != null ? pageNum : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putIfNotBlank(body, "keyword", keyword);
        String normalizedBegin = normalizeMeetingTime(beginTime, false);
        String normalizedEnd = normalizeMeetingTime(endTime, true);
        putIfNotBlank(body, "beginTime", normalizedBegin);
        putIfNotBlank(body, "endTime", normalizedEnd);
        putCsv(body, "meetingTag", meetingTag);
        if (Boolean.TRUE.equals(performanceMeetingOnly)) {
            body.put("meetingContentType", List.of("performance_meeting"));
        }
        putCsv(body, "industryCode", industryCode);
        putCsv(body, "stockCombSymbol", stockSymbol);
        putCsv(body, "institutionCode", institutionCode);
        putIfNotBlank(body, "durationCategory", durationCategory);
        return postForJson("meeting-minutes-list", SUMMARY_PREFIX + "/list-inst", body)
                .map(responseBody -> formatJsonDataResponse("meeting-minutes-list", responseBody, "港美股会议纪要列表"));
    }

    public Mono<String> meetingMinutesDetail(String roadshowId, String noteType) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("roadshowId", roadshowId);
        putIfNotBlank(body, "noteType", noteType);
        return postForJson("meeting-minutes-detail", SUMMARY_PREFIX + "/detail-inst", body)
                .map(responseBody -> formatJsonDataResponse("meeting-minutes-detail", responseBody, "港美股会议纪要详情"));
    }

    public Mono<String> researchCalendarList(String eventType,
                                             String dateFrom,
                                             String dateTo,
                                             String keyword,
                                             String marketScope,
                                             String institutionCode,
                                             String institutionName,
                                             String industryCode,
                                             String industryName,
                                             String stockCode,
                                             String stockName,
                                             List<Map<String, String>> areaFilters,
                                             String roadshowLabels,
                                             String roadshowContentTypes,
                                             String investigationLabels,
                                             String strategyMeetingTypes,
                                             Integer pageNum,
                                             Integer pageSize) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("eventType", eventType);
        body.put("pageNum", pageNum != null ? pageNum : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putIfNotBlank(body, "dateFrom", dateFrom);
        putIfNotBlank(body, "dateTo", dateTo);
        putIfNotBlank(body, "keyword", keyword);
        putCsv(body, "marketScope", marketScope);
        putCsv(body, "institutionCode", institutionCode);
        putCsv(body, "institutionName", institutionName);
        putCsv(body, "industryCode", industryCode);
        putCsv(body, "industryName", industryName);
        putCsv(body, "stockCode", stockCode);
        putCsv(body, "stockName", stockName);
        if (areaFilters != null && !areaFilters.isEmpty()) {
            body.put("areaFilters", areaFilters);
        }
        putCsv(body, "roadshowLabels", roadshowLabels);
        putCsv(body, "roadshowContentTypes", roadshowContentTypes);
        putCsv(body, "investigationLabels", investigationLabels);
        putCsv(body, "strategyMeetingTypes", strategyMeetingTypes);
        return postForJson("research-calendar-list", RESEARCH_CALENDAR_PREFIX + "/list-inst", body)
                .map(responseBody -> formatJsonDataResponse(
                        "research-calendar-list", responseBody, "研究日程列表"));
    }

    public Mono<String> researchCalendarDetail(String id, String eventType) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", id);
        body.put("eventType", eventType);
        return postForJson("research-calendar-detail", RESEARCH_CALENDAR_PREFIX + "/detail-inst", body)
                .map(responseBody -> formatJsonDataResponse(
                        "research-calendar-detail", responseBody, "研究日程详情"));
    }

    public Mono<String> instHotStockBoardList(String startDate,
                                              String endDate,
                                              String instTypeTag,
                                              String stockComboSymbolTag,
                                              String stockNameTag,
                                              Integer limit) {
        Map<String, Object> body = new LinkedHashMap<>();
        putIfNotBlank(body, "startDate", startDate);
        putIfNotBlank(body, "endDate", endDate);
        putCsv(body, "instTypeTag", instTypeTag);
        putCsv(body, "stockComboSymbolTag", stockComboSymbolTag);
        putCsv(body, "stockNameTag", stockNameTag);
        if (limit != null) {
            body.put("limit", limit);
        }
        return postForJson("inst-hot-stock-board-list", HOT_STOCKS_PREFIX + "/board/list-inst", body)
                .map(responseBody -> formatJsonDataResponse("inst-hot-stock-board-list", responseBody, "机构热议股票榜单"));
    }

    public Mono<String> searchImageChart(String queryText,
                                         String filesRange,
                                         Integer topk,
                                         String recallMode,
                                         Boolean useLlmRank,
                                         String startDate,
                                         String endDate) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("queryText", queryText);
        if (filesRange != null && !filesRange.isBlank()) {
            body.put("filesRange", splitCommaSeparated(filesRange));
        }
        body.put("topk", topk != null ? topk : 50);
        body.put("recallMode", recallMode != null && !recallMode.isBlank() ? recallMode : "both");
        body.put("useLlmRank", Boolean.TRUE.equals(useLlmRank));
        putIfNotBlank(body, "startDate", startDate);
        putIfNotBlank(body, "endDate", endDate);
        return postForJson("search-image-chart", PAIPAI_PREFIX + "/search-image", body)
                .map(responseBody -> formatJsonDataResponse("search-image-chart", responseBody, "搜图表结果"));
    }

    /**
     * DeepTask 写报告：仅异步提交。
     */
    public Mono<String> writeReportSubmit(String task,
                                          String answerRole,
                                          String startTime,
                                          String endTime,
                                          Boolean webSearch) {
        Map<String, Object> body = buildWriteReportBody(task, answerRole, startTime, endTime, webSearch);
        return postForJson("write-report-submit", DEEPTASK_REPORT_ASYNC_PATH, body)
                .map(responseBody -> formatJsonDataResponse("write-report-submit", responseBody, "写报告任务提交"));
    }

    /**
     * DeepTask 写报告：查询任务状态。
     */
    public Mono<String> writeReportStatus(String taskId) {
        Map<String, Object> body = Map.of("taskId", taskId);
        return postForJson("write-report-status", DEEPTASK_REPORT_STATUS_PATH, body)
                .map(responseBody -> formatJsonDataResponse("write-report-status", responseBody, "写报告任务状态"));
    }

    /**
     * Slides 写 PPT：仅提交生成任务。
     */
    public Mono<String> slidesPptSubmit(String question,
                                          String title,
                                          String aspectRatio,
                                          List<String> slideInstructions,
                                          Boolean outputPptx,
                                          Integer urlExpireSeconds,
                                          Boolean force) {
        Map<String, Object> body = buildSlidesPptBody(
                question, title, aspectRatio, slideInstructions, outputPptx, urlExpireSeconds, force);
        return postForJson("slides-ppt-submit", SLIDES_GENERATE_PPT_PATH, body)
                .map(responseBody -> formatJsonDataResponse("slides-ppt-submit", responseBody, "Slides PPT 任务提交"));
    }

    /**
     * Slides 写 PPT：查询任务状态。
     */
    public Mono<String> slidesPptStatus(String taskId) {
        Map<String, Object> body = Map.of("taskId", taskId);
        return postForJson("slides-ppt-status", SLIDES_PPT_STATUS_PATH, body)
                .map(responseBody -> formatJsonDataResponse("slides-ppt-status", responseBody, "Slides PPT 任务状态"));
    }

    /**
     * Slides 写 PPT：提交后轮询至 SUCCESS / FAILED。
     */
    public Mono<String> slidesPptGenerate(String question,
                                          String title,
                                          String aspectRatio,
                                          List<String> slideInstructions,
                                          Boolean outputPptx,
                                          Integer urlExpireSeconds,
                                          Boolean force) {
        Map<String, Object> body = buildSlidesPptBody(
                question, title, aspectRatio, slideInstructions, outputPptx, urlExpireSeconds, force);
        return postForJson("slides-ppt-generate-submit", SLIDES_GENERATE_PPT_PATH, body)
                .map(responseBody -> InstAsyncTaskPollSupport.parseTaskId(
                        responseBody, "slides-ppt-generate-submit", objectMapper))
                .flatMap(taskId -> pollSlidesPptUntilTerminal(taskId));
    }

    public Mono<String> a2aInstSkillList(String scopes,
                                         Integer pageNum,
                                         Integer pageSize,
                                         String name,
                                         String sortBy,
                                         String tags,
                                         String labels) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("scopes", splitCommaSeparated(scopes));
        body.put("pageNum", pageNum != null ? pageNum : 1);
        body.put("pageSize", pageSize != null ? pageSize : 10);
        putIfNotBlank(body, "name", name);
        putIfNotBlank(body, "sortBy", sortBy);
        putCsv(body, "tags", tags);
        List<Integer> labelValues = splitInts(labels);
        if (!labelValues.isEmpty()) {
            body.put("labels", labelValues);
        }
        return postForJson("a2a-inst-skill-list", A2A_INST_PREFIX + "/skill/list-inst", body)
                .map(responseBody -> formatJsonDataResponse("a2a-inst-skill-list", responseBody, "机构 PaiWork 技能列表"));
    }

    public Mono<String> a2aInstSkillEnable(String skillId, Integer enable) {
        Map<String, Object> body = Map.of("skillId", skillId, "enable", enable);
        return postForJson("a2a-inst-skill-enable", A2A_INST_PREFIX + "/skill/enable-inst", body)
                .map(responseBody -> formatJsonDataResponse("a2a-inst-skill-enable", responseBody, "机构 PaiWork 技能开关"));
    }

    public Mono<String> a2aInstTaskSend(String text,
                                      String contextId,
                                      String skillIds,
                                      String fileIds,
                                      Integer modelLevel,
                                      String taskMode,
                                      Integer historyLength) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("text", text);
        body.put("returnImmediately", true);
        putIfNotBlank(body, "contextId", contextId);
        putCsv(body, "skillIds", skillIds);
        putCsv(body, "fileIds", fileIds);
        if (modelLevel != null) {
            body.put("modelLevel", modelLevel);
        }
        putIfNotBlank(body, "taskMode", taskMode);
        if (historyLength != null) {
            body.put("historyLength", historyLength);
        }
        return postForJson("a2a-inst-task-send", A2A_INST_PREFIX + "/task/send-inst", body)
                .map(responseBody -> formatJsonDataResponse("a2a-inst-task-send", responseBody, "机构 PaiWork 任务提交"));
    }

    public Mono<String> a2aInstTaskGet(String questionId, Integer historyLength) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("questionId", questionId);
        if (historyLength != null) {
            body.put("historyLength", historyLength);
        }
        return postForJson("a2a-inst-task-get", A2A_INST_PREFIX + "/task/get-inst", body)
                .map(responseBody -> formatJsonDataResponse("a2a-inst-task-get", responseBody, "机构 PaiWork 任务状态"));
    }

    public Mono<String> a2aInstUploadInputFile(byte[] fileBytes, String fileName, String name) {
        return postForMultipart("a2a-inst-upload-input", A2A_INST_PREFIX + "/file/upload-input-inst",
                        fileBytes, fileName, name)
                .map(responseBody -> formatJsonDataResponse(
                        "a2a-inst-upload-input", responseBody, "机构 PaiWork 上传输入文件"));
    }

    public Mono<String> a2aInstDownloadFile(String questionId, String fileId) {
        Map<String, Object> body = Map.of("questionId", questionId, "fileId", fileId);
        return postForBytes("a2a-inst-download-file", A2A_INST_PREFIX + "/file/download-file-inst", body)
                .map(bytes -> presentBinary(bytes, "机构 PaiWork 任务产物"));
    }

    private static List<Integer> splitInts(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        List<Integer> values = new ArrayList<>();
        for (String part : csv.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            values.add(Integer.parseInt(trimmed));
        }
        return values;
    }

    private Map<String, Object> buildWriteReportBody(String task,
                                                     String answerRole,
                                                     String startTime,
                                                     String endTime,
                                                     Boolean webSearch) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("task", task);
        body.put("isWebSearch", Boolean.TRUE.equals(webSearch) ? 1 : 0);
        putIfNotBlank(body, "answerRole", answerRole);
        putIfNotBlank(body, "startTime", startTime);
        putIfNotBlank(body, "endTime", endTime);
        return body;
    }

    private Map<String, Object> buildSlidesPptBody(String question,
                                                   String title,
                                                   String aspectRatio,
                                                   List<String> slideInstructions,
                                                   Boolean outputPptx,
                                                   Integer urlExpireSeconds,
                                                   Boolean force) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("question", question);
        if (slideInstructions != null && !slideInstructions.isEmpty()) {
            body.put("slideInstructions", slideInstructions);
        }
        if (outputPptx != null) {
            body.put("outputPptx", outputPptx);
        }
        putIfNotBlank(body, "title", title);
        putIfNotBlank(body, "aspectRatio", aspectRatio);
        if (urlExpireSeconds != null) {
            body.put("urlExpireSeconds", urlExpireSeconds);
        }
        putIfTrue(body, "force", force);
        return body;
    }

    private Mono<String> pollSlidesPptUntilTerminal(String taskId) {
        long deadlineMs = System.currentTimeMillis()
                + openApiProperties.getSlidesPollTimeoutSeconds() * 1000L;
        return pollSlidesPpt(taskId, deadlineMs);
    }

    private Mono<String> pollSlidesPpt(String taskId, long deadlineMs) {
        Map<String, Object> body = Map.of("taskId", taskId);
        return postForJson("slides-ppt-generate-status", SLIDES_PPT_STATUS_PATH, body)
                .flatMap(responseBody -> {
                    if (InstAsyncTaskPollSupport.isSlidesTerminal(
                            responseBody, "slides-ppt-generate-status", objectMapper)) {
                        return Mono.just(formatJsonDataResponse(
                                "slides-ppt-generate", responseBody, "Slides PPT 生成结果"));
                    }
                    if (System.currentTimeMillis() >= deadlineMs) {
                        return Mono.error(new IllegalStateException(
                                "Slides PPT 轮询超时: taskId=" + taskId
                                        + ", timeoutSeconds="
                                        + openApiProperties.getSlidesPollTimeoutSeconds()));
                    }
                    String status = InstAsyncTaskPollSupport.readStatusLabel(
                            responseBody, "slides-ppt-generate-status", objectMapper);
                    log.info("[{}] Slides PPT 轮询 taskId={}, status={}", STAGE, taskId, status);
                    Duration interval = Duration.ofSeconds(openApiProperties.getSlidesPollIntervalSeconds());
                    return Mono.delay(interval).then(pollSlidesPpt(taskId, deadlineMs));
                });
    }

    /**
     * 提交 Agent 任务并轮询 status，返回最终 answer + references（替代 SSE 长连接）。
     */
    public Mono<String> stockAgent(String operation, Map<String, Object> body) {
        return submitAgentTask(operation, body)
                .flatMap(questionId -> pollAgentResult(operation, questionId));
    }

    private Mono<String> submitAgentTask(String operation, Map<String, Object> body) {
        return postForJson(operation + "-submit", AGENT_ADD_PATH, body)
                .map(responseBody -> StockAgentPollSupport.parseQuestionId(responseBody, operation, objectMapper));
    }

    private Mono<String> pollAgentResult(String operation, String questionId) {
        long deadlineMs = System.currentTimeMillis()
                + openApiProperties.getAgentPollTimeoutSeconds() * 1000L;
        return pollUntilTerminal(operation, questionId, deadlineMs)
                .flatMap(snapshot -> {
                    if (snapshot.statusCode() == StockAgentPollSupport.STATUS_SUCCESS) {
                        try {
                            return Mono.just(StockAgentPollSupport.formatAgentResult(
                                    operation, snapshot, prettyWriter));
                        } catch (JacksonException ex) {
                            return Mono.error(new IllegalStateException(
                                    "格式化 Agent 轮询结果失败: operation=" + operation
                                            + ", questionId=" + questionId, ex));
                        }
                    }
                    return Mono.error(new IllegalStateException(
                            "Agent 任务失败: operation=" + operation
                                    + ", questionId=" + questionId
                                    + ", status=" + snapshot.statusCode()
                                    + " (" + snapshot.statusLabel() + ")"));
                });
    }

    private Mono<StockAgentPollSupport.AgentPollSnapshot> pollUntilTerminal(String operation,
                                                                            String questionId,
                                                                            long deadlineMs) {
        return queryAgentStatus(operation, questionId)
                .flatMap(snapshot -> {
                    if (snapshot.terminal()) {
                        return Mono.just(snapshot);
                    }
                    if (System.currentTimeMillis() >= deadlineMs) {
                        return Mono.error(new IllegalStateException(
                                "Agent 轮询超时: operation=" + operation
                                        + ", questionId=" + questionId
                                        + ", timeoutSeconds="
                                        + openApiProperties.getAgentPollTimeoutSeconds()));
                    }
                    Duration interval = Duration.ofSeconds(openApiProperties.getAgentPollIntervalSeconds());
                    return Mono.delay(interval).then(pollUntilTerminal(operation, questionId, deadlineMs));
                });
    }

    private Mono<StockAgentPollSupport.AgentPollSnapshot> queryAgentStatus(String operation, String questionId) {
        Map<String, Object> body = Map.of("questionId", questionId);
        return postForJson(operation + "-status", AGENT_STATUS_PATH, body)
                .map(responseBody -> StockAgentPollSupport.parseStatusSnapshot(
                        responseBody, operation + "-status", questionId, objectMapper))
                .doOnNext(snapshot -> log.info(
                        "[{}] Agent 轮询 operation={}, questionId={}, status={}({})",
                        STAGE, operation, questionId, snapshot.statusCode(), snapshot.statusLabel()));
    }

    public Map<String, Object> stockMap(String stockCode, String stockName) {
        Map<String, Object> stock = new LinkedHashMap<>();
        stock.put("code", stockCode);
        stock.put("name", stockName);
        return stock;
    }

    public List<Map<String, Object>> parseStockList(String stockListSpec) {
        List<Map<String, Object>> items = new ArrayList<>();
        if (stockListSpec == null || stockListSpec.isBlank()) {
            return items;
        }
        for (String part : stockListSpec.split(",")) {
            Map<String, Object> stock = parseStockToken(part.trim());
            if (stock != null) {
                items.add(stock);
            }
        }
        return items;
    }

    public List<String> parsePictureColors(String pictureColors) {
        if (pictureColors == null || pictureColors.isBlank()) {
            return List.of();
        }
        String normalized = pictureColors.replace(',', ' ');
        List<String> colors = new ArrayList<>();
        for (String part : normalized.split("\\s+")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                colors.add(trimmed);
            }
        }
        return colors;
    }

    private Map<String, Object> parseStockToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        int index = token.indexOf(':');
        if (index <= 0 || index >= token.length() - 1) {
            throw new IllegalArgumentException("股票格式应为 CODE:NAME，例如 300014.SZ:亿纬锂能，当前值: " + token);
        }
        return stockMap(token.substring(0, index).trim(), token.substring(index + 1).trim());
    }

    private Mono<String> postForSseEvents(String operation, String path, Map<String, Object> body) {
        String jsonBody = toJson(operation, body);
        return McpRequestContext.getAppAgent()
                .flatMap(appAgent -> {
                    McpLogHelper.logRequest(log, STAGE, operation, appAgent, path, jsonBody);
                    long startMs = System.currentTimeMillis();
                    return webClient.post()
                            .uri(path)
                            .contentType(MediaType.APPLICATION_JSON)
                            .header(HttpHeaders.ACCEPT, "*/*")
                            .header(HttpHeaders.CONNECTION, "keep-alive")
                            .header("app-agent", appAgent)
                            .bodyValue(jsonBody)
                            .exchangeToMono(response -> {
                                if (response.statusCode().isError()) {
                                    return response.bodyToMono(String.class)
                                            .defaultIfEmpty("")
                                            .flatMap(responseBody -> Mono.error(
                                                    WebClientResponseException.create(
                                                            response.statusCode().value(),
                                                            response.statusCode().toString(),
                                                            response.headers().asHttpHeaders(),
                                                            responseBody.getBytes(StandardCharsets.UTF_8),
                                                            null)));
                                }
                                String contentType = response.headers().contentType()
                                        .map(Object::toString)
                                        .orElse("-");
                                McpLogHelper.logSseConnected(log, STAGE, operation, appAgent,
                                        response.statusCode().value(),
                                        System.currentTimeMillis() - startMs,
                                        contentType);
                                return collectSseEventsFromStream(
                                        response.bodyToFlux(DataBuffer.class),
                                        operation,
                                        appAgent,
                                        startMs);
                            })
                            .doOnSuccess(result -> McpLogHelper.logSuccess(
                                    log, STAGE, operation, appAgent, System.currentTimeMillis() - startMs, result))
                            .doOnError(ex -> McpLogHelper.logFailure(
                                    log, STAGE, operation, appAgent, path, jsonBody, ex))
                            .onErrorMap(ex -> new IllegalStateException(
                                    buildErrorMessage(operation, path, jsonBody, ex), ex));
                });
    }

    private Mono<String> postForJson(String operation, String path, Map<String, Object> body) {
        String jsonBody = toJson(operation, body);
        return McpRequestContext.getAppAgent()
                .flatMap(appAgent -> {
                    McpLogHelper.logRequest(log, STAGE, operation, appAgent, path, jsonBody);
                    long startMs = System.currentTimeMillis();
                    return webClient.post()
                            .uri(path)
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("app-agent", appAgent)
                            .bodyValue(jsonBody)
                            .exchangeToMono(response -> readJsonResponseBody(
                                    response, operation, path, appAgent, startMs))
                            .doOnSuccess(result -> McpLogHelper.logSuccess(
                                    log, STAGE, operation, appAgent, System.currentTimeMillis() - startMs, result))
                            .doOnError(ex -> McpLogHelper.logFailure(
                                    log, STAGE, operation, appAgent, path, jsonBody, ex))
                            .onErrorMap(ex -> new IllegalStateException(
                                    buildErrorMessage(operation, path, jsonBody, ex), ex));
                });
    }

    private Mono<byte[]> postForBytes(String operation, String path, Map<String, Object> body) {
        String jsonBody = toJson(operation, body);
        return McpRequestContext.getAppAgent()
                .flatMap(appAgent -> {
                    McpLogHelper.logRequest(log, STAGE, operation, appAgent, path, jsonBody);
                    long startMs = System.currentTimeMillis();
                    return webClient.post()
                            .uri(path)
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("app-agent", appAgent)
                            .bodyValue(jsonBody)
                            .exchangeToMono(response -> readByteResponseBody(
                                    response, operation, path, appAgent, startMs))
                            .doOnSuccess(result -> McpLogHelper.logSuccess(
                                    log, STAGE, operation, appAgent, System.currentTimeMillis() - startMs,
                                    "bytes=" + (result == null ? 0 : result.length)))
                            .doOnError(ex -> McpLogHelper.logFailure(
                                    log, STAGE, operation, appAgent, path, jsonBody, ex))
                            .onErrorMap(ex -> new IllegalStateException(
                                    buildErrorMessage(operation, path, jsonBody, ex), ex));
                });
    }

    private Mono<String> postForMultipart(String operation,
                                            String path,
                                            byte[] fileBytes,
                                            String fileName,
                                            String displayName) {
        String logSummary = "multipart file=" + fileName + ", bytes=" + (fileBytes == null ? 0 : fileBytes.length);
        return McpRequestContext.getAppAgent()
                .flatMap(appAgent -> {
                    MultipartBodyBuilder builder = new MultipartBodyBuilder();
                    builder.part("file", new ByteArrayResource(fileBytes) {
                        @Override
                        public String getFilename() {
                            return fileName;
                        }
                    });
                    if (displayName != null && !displayName.isBlank()) {
                        builder.part("name", displayName.trim());
                    }
                    McpLogHelper.logRequest(log, STAGE, operation, appAgent, path, logSummary);
                    long startMs = System.currentTimeMillis();
                    return webClient.post()
                            .uri(path)
                            .header("app-agent", appAgent)
                            .bodyValue(builder.build())
                            .exchangeToMono(response -> readJsonResponseBody(
                                    response, operation, path, appAgent, startMs))
                            .doOnSuccess(result -> McpLogHelper.logSuccess(
                                    log, STAGE, operation, appAgent, System.currentTimeMillis() - startMs, result))
                            .doOnError(ex -> McpLogHelper.logFailure(
                                    log, STAGE, operation, appAgent, path, logSummary, ex))
                            .onErrorMap(ex -> new IllegalStateException(
                                    buildErrorMessage(operation, path, logSummary, ex), ex));
                });
    }

    private Mono<String> getForJson(String operation, String path) {
        return getForJson(operation, path, Map.of());
    }

    private Mono<String> getForJson(String operation, String path, Map<String, ?> queryParams) {
        String uri = appendQuery(path, queryParams);
        return McpRequestContext.getAppAgent()
                .flatMap(appAgent -> {
                    McpLogHelper.logRequest(log, STAGE, operation, appAgent, uri, "{}");
                    long startMs = System.currentTimeMillis();
                    return webClient.get()
                            .uri(uri)
                            .accept(MediaType.APPLICATION_JSON)
                            .header("app-agent", appAgent)
                            .exchangeToMono(response -> readJsonResponseBody(
                                    response, operation, uri, appAgent, startMs))
                            .doOnSuccess(result -> McpLogHelper.logSuccess(
                                    log, STAGE, operation, appAgent, System.currentTimeMillis() - startMs, result))
                            .doOnError(ex -> McpLogHelper.logFailure(
                                    log, STAGE, operation, appAgent, uri, "{}", ex))
                            .onErrorMap(ex -> new IllegalStateException(
                                    buildErrorMessage(operation, uri, "{}", ex), ex));
                });
    }

    private Mono<String> readJsonResponseBody(ClientResponse response,
                                              String operation,
                                              String path,
                                              String appAgent,
                                              long startMs) {
        int maxBodyBytes = openApiProperties.getMaxInMemorySizeBytes();
        int httpStatus = response.statusCode().value();
        Flux<DataBuffer> bodyFlux = response.bodyToFlux(DataBuffer.class);
        Mono<ResponseBodyCollector.CollectResult> collected = ResponseBodyCollector
                .collectUtf8(bodyFlux, maxBodyBytes, startMs)
                .doOnSuccess(result -> logJsonBodyMetrics(operation, appAgent, httpStatus, startMs, result))
                .doOnError(ResponseBodyTooLargeException.class, ex -> McpLogHelper.logJsonBodyTooLarge(
                        log, STAGE, operation, appAgent, path, ex.getMaxBodyBytes(), ex.getActualBytes()));

        if (response.statusCode().isError()) {
            return collected
                    .map(ResponseBodyCollector.CollectResult::body)
                    .flatMap(responseBody -> Mono.error(WebClientResponseException.create(
                            httpStatus,
                            response.statusCode().toString(),
                            response.headers().asHttpHeaders(),
                            responseBody.getBytes(StandardCharsets.UTF_8),
                            null)));
        }
        return collected
                .flatMap(result -> {
                    if (result.body().isBlank()) {
                        return Mono.error(new IllegalStateException(
                                "Open API 返回空响应体: operation=" + operation + ", path=" + path
                                        + ", httpStatus=" + httpStatus));
                    }
                    return Mono.just(result.body());
                });
    }

    private Mono<byte[]> readByteResponseBody(ClientResponse response,
                                              String operation,
                                              String path,
                                              String appAgent,
                                              long startMs) {
        int maxBodyBytes = openApiProperties.getMaxInMemorySizeBytes();
        int httpStatus = response.statusCode().value();
        Flux<DataBuffer> bodyFlux = response.bodyToFlux(DataBuffer.class);
        Mono<ResponseBodyCollector.BytesResult> collected = ResponseBodyCollector
                .collectBytes(bodyFlux, maxBodyBytes, startMs)
                .doOnSuccess(result -> logByteBodyMetrics(operation, appAgent, httpStatus, startMs, result))
                .doOnError(ResponseBodyTooLargeException.class, ex -> McpLogHelper.logJsonBodyTooLarge(
                        log, STAGE, operation, appAgent, path, ex.getMaxBodyBytes(), ex.getActualBytes()));

        if (response.statusCode().isError()) {
            return collected
                    .map(ResponseBodyCollector.BytesResult::body)
                    .flatMap(responseBody -> Mono.error(WebClientResponseException.create(
                            httpStatus,
                            response.statusCode().toString(),
                            response.headers().asHttpHeaders(),
                            responseBody,
                            null)));
        }
        return collected
                .flatMap(result -> {
                    if (result.body().length == 0) {
                        return Mono.error(new IllegalStateException(
                                "Open API 返回空响应体: operation=" + operation + ", path=" + path
                                        + ", httpStatus=" + httpStatus));
                    }
                    return Mono.just(result.body());
                });
    }

    private void logByteBodyMetrics(String operation,
                                    String appAgent,
                                    int httpStatus,
                                    long startMs,
                                    ResponseBodyCollector.BytesResult result) {
        if (result.chunkCount() > 0) {
            McpLogHelper.logJsonBodyFirstChunk(log, STAGE, operation, appAgent, httpStatus,
                    result.firstChunkElapsedMs(), result.firstChunkBytes());
        }
        McpLogHelper.logJsonBodyComplete(log, STAGE, operation, appAgent, httpStatus,
                System.currentTimeMillis() - startMs, result.totalBytes(), result.chunkCount());
    }

    private void logJsonBodyMetrics(String operation,
                                    String appAgent,
                                    int httpStatus,
                                    long startMs,
                                    ResponseBodyCollector.CollectResult result) {
        if (result.chunkCount() > 0) {
            McpLogHelper.logJsonBodyFirstChunk(log, STAGE, operation, appAgent, httpStatus,
                    result.firstChunkElapsedMs(), result.firstChunkBytes());
        }
        McpLogHelper.logJsonBodyComplete(log, STAGE, operation, appAgent, httpStatus,
                System.currentTimeMillis() - startMs, result.totalBytes(), result.chunkCount());
    }

    private Mono<String> collectSseEventsFromStream(Flux<DataBuffer> bodyFlux,
                                                    String operation,
                                                    String appAgent,
                                                    long startMs) {
        SseEventCollector collector = new SseEventCollector();
        StringBuilder pending = new StringBuilder();
        AtomicBoolean firstChunk = new AtomicBoolean(true);
        AtomicLong totalBytes = new AtomicLong(0);
        return bodyFlux
                .doOnNext(buffer -> {
                    int chunkBytes = buffer.readableByteCount();
                    totalBytes.addAndGet(chunkBytes);
                    if (firstChunk.compareAndSet(true, false)) {
                        McpLogHelper.logSseFirstChunk(log, STAGE, operation, appAgent,
                                System.currentTimeMillis() - startMs, chunkBytes);
                    }
                    pending.append(buffer.toString(StandardCharsets.UTF_8));
                    DataBufferUtils.release(buffer);
                    logNewSseEvents(collector, pending, operation, appAgent, startMs);
                })
                .then(Mono.fromSupplier(() -> {
                    if (!pending.isEmpty()) {
                        collector.appendLine(pending.toString());
                        pending.setLength(0);
                    }
                    logNewSseEvents(collector, pending, operation, appAgent, startMs);
                    int eventsBeforeFinish = collector.eventCount();
                    String result = collector.finish();
                    for (int index = eventsBeforeFinish; index < collector.eventCount(); index++) {
                        McpLogHelper.logSseEvent(log, STAGE, operation, appAgent,
                                System.currentTimeMillis() - startMs,
                                index + 1,
                                collector.eventPreview(index));
                    }
                    McpLogHelper.logSseStreamComplete(log, STAGE, operation, appAgent,
                            System.currentTimeMillis() - startMs, collector.eventCount(), totalBytes.get());
                    return result;
                }))
                .onErrorMap(ex -> new IllegalStateException("解析 SSE 响应失败: " + ex.getMessage(), ex));
    }

    private void logNewSseEvents(SseEventCollector collector,
                                 StringBuilder pending,
                                 String operation,
                                 String appAgent,
                                 long startMs) {
        int eventsBefore = collector.eventCount();
        drainCompleteLines(pending, collector);
        for (int index = eventsBefore; index < collector.eventCount(); index++) {
            McpLogHelper.logSseEvent(log, STAGE, operation, appAgent,
                    System.currentTimeMillis() - startMs,
                    index + 1,
                    collector.eventPreview(index));
        }
    }

    private static void drainCompleteLines(StringBuilder pending, SseEventCollector collector) {
        int newlineIndex;
        while ((newlineIndex = pending.indexOf("\n")) >= 0) {
            String line = pending.substring(0, newlineIndex);
            pending.delete(0, newlineIndex + 1);
            if (line.endsWith("\r")) {
                line = line.substring(0, line.length() - 1);
            }
            collector.appendLine(line);
        }
    }

    private String formatDownloadResponse(String responseBody, String downloadType) {
        if (responseBody == null || responseBody.isBlank()) {
            return "下载响应为空，目标文件可能不存在或解析尚未生成。";
        }
        String trimmed = responseBody.stripLeading();
        if (trimmed.startsWith("PK") || trimmed.startsWith("%PDF")) {
            return "MCP 无法返回二进制文件（zip/pdf）。请改用 downloadType=markdown 获取适合阅读的解析文本。";
        }
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            try {
                JsonNode root = objectMapper.readTree(responseBody);
                JsonNode code = root.get("code");
                if (code != null && code.isNumber() && code.asInt() != 200000) {
                    String message = firstNonBlank(textValue(root, "message"), textValue(root, "msg"));
                    return "下载失败: code=" + code.asInt() + ", message=" + (message == null ? "" : message);
                }
                if (root.has("data") && root.has("code")) {
                    return formatJsonDataResponse("announcement-parsing-download", responseBody, "公告解析结果");
                }
                return "# 公告解析结果\n\n" + compactJson(root);
            } catch (Exception ex) {
                log.warn("[{}] 格式化解析下载响应失败 downloadType={}, responseBody={}",
                        STAGE, downloadType, McpLogHelper.truncate(responseBody), ex);
                return "# 公告解析结果\n\n" + responseBody;
            }
        }
        return "# 公告解析 Markdown\n\n" + responseBody;
    }

    private String formatAnnouncementPdfDownload(byte[] body) {
        if (body == null || body.length == 0) {
            return "下载响应为空，目标 PDF 可能不存在。";
        }
        if (isPdf(body)) {
            return formatBinaryPdf(body);
        }
        String text = new String(body, StandardCharsets.UTF_8);
        String trimmed = text.stripLeading();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            try {
                JsonNode root = objectMapper.readTree(text);
                JsonNode code = root.get("code");
                if (code != null && code.isNumber() && code.asInt() != 200000) {
                    String message = firstNonBlank(textValue(root, "message"), textValue(root, "msg"));
                    return "下载失败: code=" + code.asInt() + ", message=" + (message == null ? "" : message);
                }
                if (root.has("data") && root.has("code")) {
                    return formatJsonDataResponse("announcement-pdf-download", text, "公告 PDF");
                }
                return "# 公告 PDF\n\n" + compactJson(root);
            } catch (Exception ex) {
                log.warn("[{}] 格式化公告 PDF 响应失败 responseBody={}",
                        STAGE, McpLogHelper.truncate(text), ex);
                return "# 公告 PDF\n\n" + text;
            }
        }
        return "# 公告 PDF\n\n" + text;
    }

    private String formatResearchReportTextDownload(String responseBody, String downloadType) {
        if (responseBody == null || responseBody.isBlank()) {
            return "下载响应为空，研报解析结果可能尚未生成。";
        }
        String trimmed = responseBody.stripLeading();
        if (trimmed.startsWith("PK") || trimmed.startsWith("%PDF")) {
            return "当前通道拿到的是二进制内容。阅读正文请使用 downloadType=markdown；完整解析包请使用 downloadType=zip。";
        }
        String envelope = researchReportDownloadEnvelope(responseBody, "研报解析结果");
        if (envelope != null) {
            return envelope;
        }
        if ("json".equals(downloadType)) {
            return "# 研报解析 JSON\n\n" + responseBody;
        }
        return "# 研报解析 Markdown\n\n" + responseBody;
    }

    private String formatResearchReportPdfDownload(byte[] body) {
        if (body == null || body.length == 0) {
            return "下载响应为空，目标 PDF 可能不存在。";
        }
        if (isPdf(body)) {
            return "# 研报 PDF\n\nbytes: " + body.length
                    + "\nencoding: base64\n\n"
                    + Base64.getEncoder().encodeToString(body);
        }
        String text = new String(body, StandardCharsets.UTF_8);
        String envelope = researchReportDownloadEnvelope(text, "研报 PDF");
        if (envelope != null) {
            return envelope;
        }
        return "# 研报 PDF\n\n" + text;
    }

    private String formatResearchReportZipDownload(byte[] body) {
        if (body == null || body.length == 0) {
            return "下载响应为空，研报解析结果可能尚未生成。";
        }
        if (isZip(body)) {
            return "# 研报解析 ZIP\n\nbytes: " + body.length
                    + "\nencoding: base64\n\n"
                    + Base64.getEncoder().encodeToString(body);
        }
        String text = new String(body, StandardCharsets.UTF_8);
        String envelope = researchReportDownloadEnvelope(text, "研报解析 ZIP");
        if (envelope != null) {
            return envelope;
        }
        return "# 研报解析 ZIP\n\n" + text;
    }

    private String researchReportDownloadEnvelope(String responseBody, String title) {
        if (responseBody == null) {
            return null;
        }
        String trimmed = responseBody.stripLeading();
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode code = root.get("code");
            if (code != null && code.isNumber() && code.asInt() != 200000) {
                String message = firstNonBlank(textValue(root, "message"), textValue(root, "msg"));
                return "下载失败: code=" + code.asInt() + ", message=" + (message == null ? "" : message);
            }
            if (root.has("data") && root.has("code")) {
                return formatJsonDataResponse("research-report-download", responseBody, title);
            }
            return null;
        } catch (Exception ex) {
            log.warn("[{}] 格式化研报下载响应失败 title={}, responseBody={}",
                    STAGE, title, McpLogHelper.truncate(responseBody), ex);
            return "# " + title + "\n\n" + responseBody;
        }
    }

    static boolean isPdf(byte[] body) {
        return body != null
                && body.length >= 4
                && body[0] == '%'
                && body[1] == 'P'
                && body[2] == 'D'
                && body[3] == 'F';
    }

    static boolean isZip(byte[] body) {
        return body != null
                && body.length >= 2
                && body[0] == 'P'
                && body[1] == 'K';
    }

    static String formatBinaryPdf(byte[] body) {
        return "# 公告 PDF\n\nbytes: " + body.length
                + "\nencoding: base64\n\n"
                + Base64.getEncoder().encodeToString(body);
    }

    private String formatJsonDataResponse(String operation, String responseBody, String title) {
        if (responseBody == null || responseBody.isBlank()) {
            return "# " + title + "\n\nOpen API 返回空响应体";
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode data = root.get("data");
            StringBuilder builder = new StringBuilder("# ").append(title).append("\n\n");
            if (data == null || data.isNull()) {
                builder.append("无数据返回\n\n原始响应:\n").append(compactJson(root));
                return builder.toString();
            }
            builder.append(compactJson(data));
            return builder.toString();
        } catch (Exception ex) {
            log.warn("[{}] 格式化响应失败 operation={}, title={}, responseBody={}",
                    STAGE, operation, title, McpLogHelper.truncate(responseBody), ex);
            return "# " + title + "\n\n" + responseBody;
        }
    }

    private String compactJson(JsonNode node) throws JacksonException {
        return objectMapper.writeValueAsString(node);
    }

    /**
     * 构造返回给 MCP 客户端的错误信息。不包含 app-agent 等鉴权凭证。
     */
    private static String buildErrorMessage(String operation, String path, String requestBody, Throwable ex) {
        Throwable root = unwrap(ex);
        if (root instanceof WebClientResponseException responseException) {
            return "Open API 调用失败: operation=" + operation
                    + ", path=" + path
                    + ", httpStatus=" + responseException.getStatusCode().value()
                    + ", responseBody=" + McpLogHelper.truncate(responseException.getResponseBodyAsString())
                    + ", requestBody=" + McpLogHelper.truncate(requestBody);
        }
        if (root instanceof ResponseBodyTooLargeException tooLargeException) {
            return "Open API 调用失败: operation=" + operation
                    + ", path=" + path
                    + ", error=" + tooLargeException.getMessage()
                    + ", requestBody=" + McpLogHelper.truncate(requestBody);
        }
        return "Open API 调用失败: operation=" + operation
                + ", path=" + path
                + ", requestBody=" + McpLogHelper.truncate(requestBody)
                + ", error=" + root.getMessage();
    }

    private static Throwable unwrap(Throwable ex) {
        if (ex == null) {
            return null;
        }
        if (ex instanceof IllegalStateException && ex.getCause() != null && ex.getCause() != ex) {
            return ex.getCause();
        }
        return ex;
    }

    static String normalizeMeetingTime(String value, boolean endOfDay) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() == 10) {
            return trimmed + (endOfDay ? " 23:59:59" : " 00:00:00");
        }
        return trimmed;
    }

    static List<String> splitCommaSeparated(String value) {
        List<String> items = new ArrayList<>();
        if (value == null || value.isBlank()) {
            return items;
        }
        for (String part : value.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                items.add(trimmed);
            }
        }
        return items;
    }

    static String appendQuery(String path, Map<String, ?> queryParams) {
        if (queryParams == null || queryParams.isEmpty()) {
            return path;
        }
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(path);
        boolean any = false;
        for (Map.Entry<String, ?> entry : queryParams.entrySet()) {
            Object value = entry.getValue();
            if (value == null) {
                continue;
            }
            String text = String.valueOf(value);
            if (text.isBlank()) {
                continue;
            }
            builder.queryParam(entry.getKey(), text);
            any = true;
        }
        return any ? builder.encode().build().toUriString() : path;
    }

    private static void putCsv(Map<String, Object> body, String key, String csv) {
        List<String> items = splitCommaSeparated(csv);
        if (!items.isEmpty()) {
            body.put(key, items);
        }
    }

    private static void putIfNotBlank(Map<String, Object> body, String key, String value) {
        if (value != null && !value.isBlank()) {
            body.put(key, value);
        }
    }

    private static void putIfTrue(Map<String, Object> body, String key, Boolean value) {
        if (Boolean.TRUE.equals(value)) {
            body.put(key, Boolean.TRUE);
        }
    }

    private static String textValue(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        if (second != null && !second.isBlank()) {
            return second;
        }
        return null;
    }

    private String toJson(String operation, Map<String, Object> body) {
        return writeJson(operation, body);
    }

    /**
     * SaaS 客户端复用同一套鉴权、日志和响应格式化。
     */
    Mono<String> postJson(String operation, String path, Map<String, Object> body, String title) {
        return postForJson(operation, path, body)
                .map(responseBody -> formatJsonDataResponse(operation, responseBody, title));
    }

    Mono<String> getJson(String operation, String path, Map<String, ?> query, String title) {
        return getForJson(operation, path, query)
                .map(responseBody -> formatJsonDataResponse(operation, responseBody, title));
    }

    Mono<String> postJsonValue(String operation, String path, Object body, String title) {
        return postRawJson(operation, path, body)
                .map(responseBody -> formatJsonDataResponse(operation, responseBody, title));
    }

    Mono<String> postRaw(String operation, String path, Map<String, Object> body) {
        return postForJson(operation, path, body);
    }

    Mono<String> postBinary(String operation, String path, Map<String, Object> body, String title) {
        return postForBytes(operation, path, body)
                .map(bytes -> presentBinary(bytes, title));
    }

    Mono<String> getBinary(String operation, String path, Map<String, ?> query, String title) {
        return getForBytes(operation, path, query)
                .map(bytes -> presentBinary(bytes, title));
    }

    String presentJson(String operation, String responseBody, String title) {
        return formatJsonDataResponse(operation, responseBody, title);
    }

    private Mono<String> postRawJson(String operation, String path, Object body) {
        String jsonBody = writeJson(operation, body);
        return McpRequestContext.getAppAgent()
                .flatMap(appAgent -> {
                    McpLogHelper.logRequest(log, STAGE, operation, appAgent, path, jsonBody);
                    long startMs = System.currentTimeMillis();
                    return webClient.post()
                            .uri(path)
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("app-agent", appAgent)
                            .bodyValue(jsonBody)
                            .exchangeToMono(response -> readJsonResponseBody(
                                    response, operation, path, appAgent, startMs))
                            .doOnSuccess(result -> McpLogHelper.logSuccess(
                                    log, STAGE, operation, appAgent, System.currentTimeMillis() - startMs, result))
                            .doOnError(ex -> McpLogHelper.logFailure(
                                    log, STAGE, operation, appAgent, path, jsonBody, ex))
                            .onErrorMap(ex -> new IllegalStateException(
                                    buildErrorMessage(operation, path, jsonBody, ex), ex));
                });
    }

    private Mono<byte[]> getForBytes(String operation, String path, Map<String, ?> queryParams) {
        String uri = appendQuery(path, queryParams);
        return McpRequestContext.getAppAgent()
                .flatMap(appAgent -> {
                    McpLogHelper.logRequest(log, STAGE, operation, appAgent, uri, "{}");
                    long startMs = System.currentTimeMillis();
                    return webClient.get()
                            .uri(uri)
                            .header("app-agent", appAgent)
                            .exchangeToMono(response -> readByteResponseBody(
                                    response, operation, uri, appAgent, startMs))
                            .doOnSuccess(result -> McpLogHelper.logSuccess(
                                    log, STAGE, operation, appAgent, System.currentTimeMillis() - startMs,
                                    "bytes=" + (result == null ? 0 : result.length)))
                            .doOnError(ex -> McpLogHelper.logFailure(
                                    log, STAGE, operation, appAgent, uri, "{}", ex))
                            .onErrorMap(ex -> new IllegalStateException(
                                    buildErrorMessage(operation, uri, "{}", ex), ex));
                });
    }

    private String presentBinary(byte[] body, String title) {
        if (body == null || body.length == 0) {
            return "下载响应为空，目标文件可能不存在或尚未生成。";
        }
        if (isPdf(body) || isZip(body) || !isMostlyText(body)) {
            return "# " + title + "\n\nbytes: " + body.length
                    + "\nencoding: base64\n\n"
                    + Base64.getEncoder().encodeToString(body);
        }
        String text = new String(body, StandardCharsets.UTF_8);
        String trimmed = text.stripLeading();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            try {
                JsonNode root = objectMapper.readTree(text);
                JsonNode code = root.get("code");
                if (code != null && code.isNumber()) {
                    int codeValue = code.asInt();
                    if (codeValue != 200000 && codeValue != 200) {
                        String message = firstNonBlank(textValue(root, "message"), textValue(root, "msg"));
                        return "下载失败: code=" + codeValue + ", message=" + (message == null ? "" : message);
                    }
                    if (root.has("data")) {
                        return formatJsonDataResponse(title, text, title);
                    }
                }
            } catch (Exception ex) {
                log.warn("[{}] 格式化二进制响应失败 title={}, responseBody={}",
                        STAGE, title, McpLogHelper.truncate(text), ex);
            }
        }
        return "# " + title + "\n\n" + text;
    }

    private static boolean isMostlyText(byte[] body) {
        int sample = Math.min(body.length, 512);
        int suspicious = 0;
        for (int i = 0; i < sample; i++) {
            int value = body[i] & 0xFF;
            if (value == 9 || value == 10 || value == 13) {
                continue;
            }
            if (value < 32 || value == 127) {
                suspicious++;
            }
        }
        return suspicious * 20 < Math.max(sample, 1);
    }

    private String writeJson(String operation, Object body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JacksonException ex) {
            log.error("[{}] 序列化请求体失败 operation={}, body={}", STAGE, operation, body, ex);
            throw new IllegalStateException("序列化请求体失败: operation=" + operation, ex);
        }
    }
}
