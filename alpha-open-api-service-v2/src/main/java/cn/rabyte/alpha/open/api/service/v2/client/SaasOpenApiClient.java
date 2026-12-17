package cn.rabyte.alpha.open.api.service.v2.client;

import cn.rabyte.alpha.open.api.service.v2.config.OpenApiProperties;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * SaaS OpenPai 接口。路径不带 {@code -inst}，与 alphapai-research skill 对齐。
 */
@Component
public class SaasOpenApiClient {

    private static final String ANN_PREFIX = "/open-api/v1/announcement";

    private static final String REPORT_PREFIX = "/open-api/v1/report";

    private static final String COMMENT_PREFIX = "/open-api/v1/comments";

    private static final String BLUEBOOK_PREFIX = "/open-api/v1/blue/books";

    private static final String SOCIAL_PREFIX = "/open-api/v1/social/media";

    private static final String SUMMARY_PREFIX = "/open-api/v1/summary";

    private static final String HOT_STOCKS_PREFIX = "/open-api/v1/hot/stocks";

    private static final String PARSING_DOWNLOAD_PATH = "/open-api/v1/common/parsing/download";

    private static final String DA_QUERY_PATH = "/open-api/v1/paipai/da-query";

    private static final String QA_ADD_PATH = "/open-api/v1/paipai/qa-text/add";

    private static final String QA_STATUS_PATH = "/open-api/v1/paipai/qa-text/status";

    private static final String FOLLOW_PREFIX = "/open-api/v1/stock/follow";

    private static final String RECORD_PREFIX = "/open-api/v1/record/convert";

    private static final String BOOKING_PREFIX = "/open-api/v1/reservation/meeting";

    private static final String SAAS_POINTS_PREFIX = "/open-api/v1/points/saas";

    private static final String A2A_PREFIX = "/open-api/v1/a2a";

    private static final int QA_STATUS_FAILED = 0;

    private static final int QA_STATUS_SUCCESS = 1;

    private static final int QA_STATUS_NOT_FOUND = 5;

    private static final Set<String> PII_FIELDS = Set.of(
            "mobile", "phone", "email", "mail", "name",
            "institutionFullName", "institutionShortName", "customerManagerName");

    private static final Pattern MOBILE = Pattern.compile("^1[3-9]\\d{9}$");

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final OpenApiClient openApiClient;

    private final OpenApiProperties openApiProperties;

    private final ObjectMapper objectMapper;

    public SaasOpenApiClient(OpenApiClient openApiClient,
                                 OpenApiProperties openApiProperties,
                                 ObjectMapper objectMapper) {
        this.openApiClient = openApiClient;
        this.openApiProperties = openApiProperties;
        this.objectMapper = objectMapper;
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
        Map<String, Object> body = paged(pageNum, pageSize, 1, 20);
        putText(body, "keyword", keyword);
        putText(body, "endDateFrom", endDateFrom);
        putText(body, "endDateTo", endDateTo);
        putText(body, "publishFrom", publishFrom);
        putText(body, "publishTo", publishTo);
        putCsv(body, "industryCode", industryCode);
        putCsv(body, "industryName", industryName);
        putCsv(body, "stockCode", stockCode);
        putCsv(body, "stockName", stockName);
        putCsv(body, "market", market);
        putCsv(body, "announcementTypeCode", announcementTypeCode);
        putCsv(body, "announcementType", announcementType);
        putText(body, "sortBy", sortBy);
        putText(body, "sortOrder", sortOrder);
        return openApiClient.postJson("saas-announcement-list", ANN_PREFIX + "/list", body, "公告列表");
    }

    public Mono<String> announcementParsingDownload(String announcementId, String downloadType) {
        return parsingDownload("saas-announcement-parsing-download", announcementId, "announcement", downloadType, "公告解析结果");
    }

    public Mono<String> announcementPdfDownload(String announcementId) {
        return openApiClient.postBinary(
                "saas-announcement-pdf-download",
                ANN_PREFIX + "/pdf/download",
                Map.of("id", announcementId),
                "公告 PDF");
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
        body.put("reportScope", reportScope);
        putText(body, "keyword", keyword);
        putText(body, "startDate", startDate);
        putText(body, "endDate", endDate);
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
        putText(body, "pageCountRange", pageCountRange);
        return openApiClient.postJson("saas-research-report-list", REPORT_PREFIX + "/list", body, "机构研报列表");
    }

    public Mono<String> researchReportDetail(String reportId) {
        return openApiClient.postJson(
                "saas-research-report-detail",
                REPORT_PREFIX + "/detail",
                Map.of("reportId", reportId),
                "机构研报详情");
    }

    public Mono<String> researchReportPdfDownload(String reportId) {
        return openApiClient.postBinary(
                "saas-research-report-pdf-download",
                REPORT_PREFIX + "/pdf/download",
                Map.of("reportId", reportId),
                "研报 PDF");
    }

    public Mono<String> researchReportParsingDownload(String documentId, String documentType, String downloadType) {
        return parsingDownload(
                "saas-research-report-parsing-download", documentId, documentType, downloadType, "研报解析结果");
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
                                                String stockName) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("page", page != null ? page : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putText(body, "commentScope", commentScope);
        putText(body, "keyword", keyword);
        putText(body, "startDate", startDate);
        putText(body, "endDate", endDate);
        putCsv(body, "industryCode", industryCode);
        putCsv(body, "industryName", industryName);
        putCsv(body, "subjectCode", subjectCode);
        putCsv(body, "subjectName", subjectName);
        putCsv(body, "stockCombSymbol", stockCombSymbol);
        putCsv(body, "stockName", stockName);
        return openApiClient.postJson(
                "saas-brokerage-commentary-list", COMMENT_PREFIX + "/list", body, "点评列表");
    }

    public Mono<String> brokerageCommentaryDetail(String commentId) {
        return openApiClient.postJson(
                "saas-brokerage-commentary-detail",
                COMMENT_PREFIX + "/detail",
                Map.of("commentId", OpenApiClient.splitCommaSeparated(commentId)),
                "点评详情");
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
        body.put("marketScope", marketScope);
        putCsv(body, "eventType", eventType);
        putCsv(body, "stockCombSymbol", stockCombSymbol);
        putText(body, "startDate", startDate);
        putText(body, "endDate", endDate);
        return openApiClient.postJson(
                "saas-brokerage-commentary-event-list", COMMENT_PREFIX + "/event/list", body, "业绩点评专属列表");
    }

    public Mono<String> bluebookBatchList(String batchType,
                                          String batchScope,
                                          String startDate,
                                          String endDate,
                                          String keyword,
                                          Integer page,
                                          Integer pageSize) {
        Map<String, Object> body = bluebookBody(batchType, batchScope, page, pageSize);
        putText(body, "startDate", startDate);
        putText(body, "endDate", endDate);
        if (keyword != null) {
            body.put("keyword", keyword);
        }
        return openApiClient.postJson("saas-bluebook-batch-list", BLUEBOOK_PREFIX + "/batch/list", body, "蓝宝书批次列表");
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
        Map<String, Object> body = bluebookBody(batchType, batchScope, page, pageSize);
        putText(body, "startDate", startDate);
        putText(body, "endDate", endDate);
        if (keyword != null) {
            body.put("keyword", keyword);
        }
        putCsv(body, "stockComboSymbolTag", stockComboSymbolTag);
        putCsv(body, "stockNameTag", stockNameTag);
        if (minHeatLevel != null) {
            body.put("minHeatLevel", minHeatLevel);
        }
        return openApiClient.postJson("saas-bluebook-topic-list", BLUEBOOK_PREFIX + "/topic/list", body, "蓝宝书热门话题");
    }

    public Mono<String> bluebookTopicDetail(Long topicId, String batchScope) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("topicId", topicId);
        body.put("batchScope", batchScope);
        return openApiClient.postJson(
                "saas-bluebook-topic-detail", BLUEBOOK_PREFIX + "/topic/detail", body, "蓝宝书话题详情");
    }

    public Mono<String> meetingMinutesList(String meetingMarketType,
                                           Integer pageNum,
                                           Integer pageSize,
                                           String keyword,
                                           String beginTime,
                                           String endTime,
                                           String meetingTag,
                                           String contentType,
                                           String industryCode,
                                           String stockSymbol,
                                           String institutionCode,
                                           String durationCategory) {
        Map<String, Object> body = paged(pageNum, pageSize, 1, 20);
        body.put("meetingMarketType", meetingMarketType);
        putText(body, "keyword", keyword);
        putText(body, "beginTime", OpenApiClient.normalizeMeetingTime(beginTime, false));
        putText(body, "endTime", OpenApiClient.normalizeMeetingTime(endTime, true));
        putCsv(body, "meetingTag", meetingTag);
        putCsv(body, "meetingContentType", contentType);
        putCsv(body, "industryCode", industryCode);
        putCsv(body, "stockCombSymbol", stockSymbol);
        putCsv(body, "institutionCode", institutionCode);
        putText(body, "durationCategory", durationCategory);
        return openApiClient.postJson("saas-meeting-minutes-list", SUMMARY_PREFIX + "/list", body, "会议纪要列表");
    }

    public Mono<String> meetingMinutesDetail(String roadshowId, String noteType) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("roadshowId", roadshowId);
        body.put("noteType", noteType);
        return openApiClient.postJson("saas-meeting-minutes-detail", SUMMARY_PREFIX + "/detail", body, "会议纪要详情");
    }

    public Mono<String> hotStockBoardList(String startDate,
                                          String endDate,
                                          String instTypeTag,
                                          String stockComboSymbolTag,
                                          String stockNameTag,
                                          Integer limit) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("limit", limit != null ? limit : 10);
        putText(body, "startDate", startDate);
        putText(body, "endDate", endDate);
        putCsv(body, "instTypeTag", instTypeTag);
        putCsv(body, "stockComboSymbolTag", stockComboSymbolTag);
        putCsv(body, "stockNameTag", stockNameTag);
        return openApiClient.postJson("hot-stock-board-list", HOT_STOCKS_PREFIX + "/board/list", body, "机构热议股票榜单");
    }

    public Mono<String> daQuery(String question) {
        return openApiClient.postJson("da-query", DA_QUERY_PATH, Map.of("question", question), "金融数据自然语言查询结果");
    }

    public Mono<String> qa(String question,
                           List<String> context,
                           String mode,
                           Boolean webSearch,
                           Boolean deepReasoning,
                           Boolean autoRoute,
                           String startTime,
                           String endTime) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("question", question);
        body.put("mode", mode);
        body.put("isAutoRoute", autoRoute == null || autoRoute);
        if (context != null && !context.isEmpty()) {
            body.put("context", context);
        }
        if (Boolean.TRUE.equals(webSearch)) {
            body.put("isWebSearch", true);
        }
        if (Boolean.TRUE.equals(deepReasoning)) {
            body.put("isDeepReasoning", true);
        }
        putText(body, "requestSelectStartTime", startTime);
        putText(body, "requestSelectEndTime", endTime);
        long timeoutSeconds = openApiProperties.getAgentPollTimeoutSeconds();
        long deadlineMs = System.currentTimeMillis() + timeoutSeconds * 1000L;
        Duration interval = Duration.ofSeconds(Math.max(1, openApiProperties.getAgentPollIntervalSeconds()));
        return openApiClient.postRaw("qa-add", QA_ADD_PATH, body)
                .flatMap(responseBody -> pollQa(parseQuestionId(responseBody), deadlineMs, interval));
    }

    public Mono<String> watchlistList(String groupCode, Boolean checkGroup) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("checkGroup", Boolean.TRUE.equals(checkGroup));
        putText(body, "groupCode", groupCode);
        return openApiClient.postJson("watchlist-list", FOLLOW_PREFIX + "/list", body, "自选股列表");
    }

    public Mono<String> watchlistExist(String stockCode) {
        return openApiClient.getJson(
                "watchlist-exist", FOLLOW_PREFIX + "/exist", Map.of("stockCode", stockCode), "是否已自选");
    }

    public Mono<String> watchlistNum() {
        return openApiClient.getJson("watchlist-num", FOLLOW_PREFIX + "/num", Map.of(), "自选关注数量");
    }

    public Mono<String> watchlistGroupList() {
        return openApiClient.getJson("watchlist-group-list", FOLLOW_PREFIX + "/group/list", Map.of(), "自选分组列表");
    }

    public Mono<String> watchlistGroupAdd(String groupName) {
        return openApiClient.postJson(
                "watchlist-group-add", FOLLOW_PREFIX + "/group/add", Map.of("groupName", groupName), "新增自选分组");
    }

    public Mono<String> watchlistFollow(String stockCodes, String groupCode) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("stockCodes", OpenApiClient.splitCommaSeparated(stockCodes));
        body.put("groupCode", groupCode == null ? "" : groupCode);
        return openApiClient.postJson("watchlist-follow", FOLLOW_PREFIX + "/follow/multi", body, "关注个股");
    }

    public Mono<String> watchlistUnfollow(String stockCodes, String groupCode) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("stockCodes", OpenApiClient.splitCommaSeparated(stockCodes));
        putText(body, "groupCode", groupCode);
        return openApiClient.postJson("watchlist-unfollow", FOLLOW_PREFIX + "/unfollow/multi", body, "取消关注个股");
    }

    public Mono<String> watchlistGroupDelete(String groupCodes) {
        return openApiClient.postJsonValue(
                "watchlist-group-delete",
                FOLLOW_PREFIX + "/group/delete",
                OpenApiClient.splitCommaSeparated(groupCodes),
                "删除自选分组");
    }

    public Mono<String> socialAccountList() {
        return openApiClient.getJson("social-account-list", SOCIAL_PREFIX + "/account/list", Map.of(), "可订阅公众号列表");
    }

    public Mono<String> socialAccountSearch(String word, Integer pageNum, Integer pageSize) {
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("word", word);
        query.put("pageNum", pageNum != null ? pageNum : 1);
        query.put("pageSize", pageSize != null ? pageSize : 20);
        return openApiClient.getJson("saas-social-account-search", SOCIAL_PREFIX + "/account/search", query, "公众号搜索");
    }

    public Mono<String> socialAccountDetail(String accountId, String supplierId) {
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("id", accountId);
        query.put("supplierId", blankToNullToken(supplierId));
        return openApiClient.getJson("social-account-detail", SOCIAL_PREFIX + "/account/detail", query, "公众号详情");
    }

    public Mono<String> socialSubscribeList(Boolean starOnly) {
        Map<String, Object> query = new LinkedHashMap<>();
        if (Boolean.TRUE.equals(starOnly)) {
            query.put("isStar", true);
        }
        return openApiClient.getJson("social-subscribe-list", SOCIAL_PREFIX + "/subscribe/list", query, "已订阅公众号");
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
        putText(body, "word", word);
        putCsv(body, "industry", industry);
        putCsv(body, "stock", stock);
        putCsv(body, "institution", institution);
        putText(body, "startDate", startDate);
        putText(body, "endDate", endDate);
        putText(body, "sourceName", sourceName);
        if (psnWrite != null) {
            body.put("psnWrite", psnWrite);
        }
        return openApiClient.postJson("saas-social-article-list", SOCIAL_PREFIX + "/article/list", body, "社媒文章列表");
    }

    public Mono<String> socialArticleDetail(String articleId, String supplierId) {
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("id", articleId);
        query.put("supplierId", blankToNullToken(supplierId));
        return openApiClient.getJson("saas-social-article-detail", SOCIAL_PREFIX + "/article/detail", query, "社媒文章详情");
    }

    public Mono<String> socialSubscribe(String ids) {
        return openApiClient.postJsonValue(
                "social-subscribe", SOCIAL_PREFIX + "/subscribe", OpenApiClient.splitCommaSeparated(ids), "订阅公众号");
    }

    public Mono<String> socialUnsubscribe(String ids) {
        return openApiClient.postJsonValue(
                "social-unsubscribe", SOCIAL_PREFIX + "/unsubscribe", OpenApiClient.splitCommaSeparated(ids), "取消订阅公众号");
    }

    public Mono<String> recordingSubmitUrl(String url,
                                           Boolean needTranslate,
                                           String targetLanguage,
                                           String sourceLanguage,
                                           Integer asrVersion) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("url", url);
        body.put("needTranslate", Boolean.TRUE.equals(needTranslate));
        putText(body, "targetLanguage", targetLanguage);
        putText(body, "sourceLanguage", sourceLanguage);
        if (asrVersion != null) {
            body.put("asrVersion", asrVersion);
        }
        return openApiClient.postJson("recording-submit-url", RECORD_PREFIX + "/task/url/submit", body, "录音转记任务提交");
    }

    public Mono<String> recordingSubmitFile(String uploadFileName,
                                            Integer fileId,
                                            Integer languageType,
                                            Integer fileType,
                                            String uploadFileUrl,
                                            String sourceLanguage,
                                            Integer asrVersion) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("uploadFileName", uploadFileName);
        body.put("fileId", fileId);
        body.put("languageType", languageType);
        body.put("fileType", fileType);
        putText(body, "uploadFileUrl", uploadFileUrl);
        putText(body, "sourceLanguage", sourceLanguage);
        if (asrVersion != null) {
            body.put("asrVersion", asrVersion);
        }
        return openApiClient.postJson("recording-submit-file", RECORD_PREFIX + "/task/add", body, "录音转记文件任务");
    }

    public Mono<String> recordingQuery(String uploadFileName, Integer status, String recordId, Integer pageNum, Integer pageSize) {
        Map<String, Object> body = paged(pageNum, pageSize, 1, 10);
        putText(body, "uploadFileName", uploadFileName);
        if (status != null) {
            body.put("status", status);
        }
        putText(body, "recordId", recordId);
        return openApiClient.postJson("recording-query", RECORD_PREFIX + "/task/query", body, "录音转记任务列表");
    }

    public Mono<String> recordingNewest() {
        return openApiClient.getJson("recording-newest", RECORD_PREFIX + "/task/newest", Map.of(), "最新录音转记任务");
    }

    public Mono<String> recordingDetail(String taskId) {
        return openApiClient.getJson(
                "recording-detail", RECORD_PREFIX + "/task/detail", Map.of("taskId", taskId), "录音转记任务详情");
    }

    public Mono<String> recordingDownload(String taskId) {
        return openApiClient.getBinary(
                "recording-download", RECORD_PREFIX + "/task/download", Map.of("taskId", taskId), "录音转记结果");
    }

    public Mono<String> meetingBookingList(Integer page,
                                           Integer pageSize,
                                           String scope,
                                           String status,
                                           String keyword,
                                           String meetingTimeFrom,
                                           String meetingTimeTo,
                                           String reservedTimeFrom,
                                           String reservedTimeTo,
                                           String industryTag,
                                           String organizations,
                                           String marketTag) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("scope", scope);
        body.put("page", page != null ? page : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putCsv(body, "status", status);
        putText(body, "keyword", keyword);
        putText(body, "meetingTimeFrom", meetingTimeFrom);
        putText(body, "meetingTimeTo", meetingTimeTo);
        putText(body, "reservedTimeFrom", reservedTimeFrom);
        putText(body, "reservedTimeTo", reservedTimeTo);
        putCsv(body, "industryTag", industryTag);
        putCsv(body, "organizations", organizations);
        putCsv(body, "marketTag", marketTag);
        return openApiClient.postJson("meeting-booking-list", BOOKING_PREFIX + "/list", body, "预约会议列表");
    }

    public Mono<String> meetingBookingDelete(String msgId, String scope) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("msgId", msgId);
        body.put("scope", scope == null || scope.isBlank() ? "my" : scope);
        return openApiClient.postJson("meeting-booking-delete", BOOKING_PREFIX + "/delete", body, "删除预约会议");
    }

    public Mono<String> meetingBookingGeneratedList(Integer page,
                                                    Integer pageSize,
                                                    String scope,
                                                    String keyword,
                                                    String stockTag,
                                                    String contentTypeTag,
                                                    Boolean hasAsrNote,
                                                    Boolean hasAiNote) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("scope", scope);
        body.put("page", page != null ? page : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        putText(body, "keyword", keyword);
        putCsv(body, "stockTag", stockTag);
        putCsv(body, "contentTypeTag", contentTypeTag);
        if (hasAsrNote != null) {
            body.put("hasAsrNote", hasAsrNote);
        }
        if (hasAiNote != null) {
            body.put("hasAiNote", hasAiNote);
        }
        return openApiClient.postJson(
                "meeting-booking-generated-list", BOOKING_PREFIX + "/generated/list", body, "已生成会议列表");
    }

    public Mono<String> meetingBookingSummaryDetail(String summaryId, String noteType) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("summaryId", summaryId);
        body.put("noteType", noteType);
        body.put("format", "markdown");
        return openApiClient.postJson(
                "meeting-booking-summary-detail", BOOKING_PREFIX + "/summary/detail", body, "预约会议纪要详情");
    }

    public Mono<String> saasPointsAccount() {
        return openApiClient.getJson("saas-points-account", SAAS_POINTS_PREFIX + "/account", Map.of(), "SaaS 研值账户");
    }

    public Mono<String> saasPointsFlows(Integer pageNum,
                                       Integer pageSize,
                                       String direction,
                                       String startTime,
                                       String endTime) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("pageNum", pageNum);
        body.put("pageSize", pageSize);
        body.put("direction", OpenApiClient.splitCommaSeparated(direction));
        body.put("startTime", startTime == null ? "" : startTime);
        body.put("endTime", endTime == null ? "" : endTime);
        return openApiClient.postRaw("saas-points-flows", SAAS_POINTS_PREFIX + "/flows", body)
                .map(this::maskPii)
                .map(responseBody -> openApiClient.presentJson("saas-points-flows", responseBody, "SaaS 研值流水"));
    }

    public Mono<String> a2aSkillList(String scopes,
                                    Integer pageNum,
                                    Integer pageSize,
                                    String name,
                                    String sortBy,
                                    String tags,
                                    String labels) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("scopes", OpenApiClient.splitCommaSeparated(scopes));
        body.put("pageNum", pageNum != null ? pageNum : 1);
        body.put("pageSize", pageSize != null ? pageSize : 10);
        putText(body, "name", name);
        putText(body, "sortBy", sortBy);
        putCsv(body, "tags", tags);
        List<Integer> labelValues = splitInts(labels);
        if (!labelValues.isEmpty()) {
            body.put("labels", labelValues);
        }
        return openApiClient.postJson("a2a-skill-list", A2A_PREFIX + "/skill/list", body, "PaiWork 技能列表");
    }

    public Mono<String> a2aSkillEnable(String skillId, Integer enable) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("skillId", skillId);
        body.put("enable", enable);
        return openApiClient.postJson("a2a-skill-enable", A2A_PREFIX + "/skill/enable", body, "PaiWork 技能开关");
    }

    public Mono<String> a2aTaskSend(String text,
                                   String messageId,
                                   String contextId,
                                   String taskId,
                                   String skillIds,
                                   String fileIds,
                                   Integer modelLevel,
                                   String taskMode,
                                   Boolean returnImmediately,
                                   Integer historyLength) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("text", text);
        body.put("returnImmediately", returnImmediately == null || returnImmediately);
        putText(body, "messageId", messageId);
        putText(body, "contextId", contextId);
        putText(body, "taskId", taskId);
        putCsv(body, "skillIds", skillIds);
        putCsv(body, "fileIds", fileIds);
        if (modelLevel != null) {
            body.put("modelLevel", modelLevel);
        }
        putText(body, "taskMode", taskMode);
        if (historyLength != null) {
            body.put("historyLength", historyLength);
        }
        return openApiClient.postJson("a2a-task-send", A2A_PREFIX + "/task/send", body, "PaiWork 任务提交");
    }

    public Mono<String> a2aTaskGet(String taskId, String messageId, Integer historyLength) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("taskId", taskId);
        putText(body, "messageId", messageId);
        if (historyLength != null) {
            body.put("historyLength", historyLength);
        }
        return openApiClient.postJson("a2a-task-get", A2A_PREFIX + "/task/get", body, "PaiWork 任务状态");
    }

    public Mono<String> a2aDownloadInfo(String messageId, String fileId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messageId", messageId);
        body.put("fileId", fileId);
        return openApiClient.postJson("a2a-download-info", A2A_PREFIX + "/file/download-info", body, "PaiWork 文件下载信息");
    }

    public Mono<String> a2aDownload(String messageId, String downloadUrl) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messageId", messageId);
        body.put("downloadUrl", downloadUrl);
        return openApiClient.postBinary("a2a-download", A2A_PREFIX + "/file/download", body, "PaiWork 文件");
    }

    private Mono<String> parsingDownload(String operation,
                                         String documentId,
                                         String documentType,
                                         String downloadType,
                                         String title) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("documentId", documentId);
        body.put("documentType", documentType);
        body.put("downloadType", downloadType);
        return openApiClient.postBinary(operation, PARSING_DOWNLOAD_PATH, body, title);
    }

    private Mono<String> pollQa(String questionId, long deadlineMs, Duration interval) {
        Map<String, Object> body = Map.of("questionId", questionId);
        return openApiClient.postRaw("qa-status", QA_STATUS_PATH, body)
                .flatMap(responseBody -> {
                    JsonNode root = readTree(responseBody, "qa-status");
                    ensureSuccess(root, "qa-status");
                    JsonNode data = root.path("data");
                    int status = data.path("status").asInt(-1);
                    if (status == QA_STATUS_SUCCESS) {
                        return Mono.just(formatQaResult(questionId, data));
                    }
                    if (status == QA_STATUS_FAILED) {
                        return Mono.error(new IllegalStateException(
                                "PaiPai 问答失败: questionId=" + questionId + ", status=" + status));
                    }
                    if (status == QA_STATUS_NOT_FOUND) {
                        return Mono.error(new IllegalStateException(
                                "PaiPai 问答不存在: questionId=" + questionId));
                    }
                    if (status != 2 && status != 3 && status != 4) {
                        return Mono.error(new IllegalStateException(
                                "PaiPai 问答未知状态: questionId=" + questionId + ", status=" + status));
                    }
                    if (System.currentTimeMillis() >= deadlineMs) {
                        return Mono.error(new IllegalStateException(
                                "PaiPai 问答轮询超时: questionId=" + questionId
                                        + ", timeoutSeconds=" + openApiProperties.getAgentPollTimeoutSeconds()));
                    }
                    return Mono.delay(interval).then(pollQa(questionId, deadlineMs, interval));
                });
    }

    private String formatQaResult(String questionId, JsonNode data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200000);
        result.put("message", "success");
        result.put("questionId", questionId);
        result.put("answer", data.path("answer").asText(""));
        JsonNode references = data.get("references");
        result.put("references", references == null || references.isNull() ? List.of() : references);
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result);
        } catch (Exception ex) {
            throw new IllegalStateException("格式化 PaiPai 问答结果失败: questionId=" + questionId, ex);
        }
    }

    private String parseQuestionId(String responseBody) {
        JsonNode root = readTree(responseBody, "qa-add");
        ensureSuccess(root, "qa-add");
        String questionId = root.path("data").path("questionId").asText(null);
        if (questionId == null || questionId.isBlank()) {
            throw new IllegalStateException("PaiPai 问答提交成功但未返回 questionId");
        }
        return questionId;
    }

    private JsonNode readTree(String responseBody, String operation) {
        try {
            return objectMapper.readTree(responseBody);
        } catch (Exception ex) {
            throw new IllegalStateException("解析 Open API 响应失败: operation=" + operation, ex);
        }
    }

    private static void ensureSuccess(JsonNode root, String operation) {
        JsonNode code = root.get("code");
        if (code == null || !code.isNumber()) {
            throw new IllegalStateException("Open API 响应缺少 code: operation=" + operation);
        }
        int value = code.asInt();
        if (value != 200000 && value != 200) {
            String message = root.path("message").asText("");
            if (message.isBlank()) {
                message = root.path("msg").asText("");
            }
            throw new IllegalStateException("Open API 业务失败: operation=" + operation
                    + ", code=" + value + ", message=" + message);
        }
    }

    private String maskPii(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return responseBody;
        }
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            maskNode(root);
            return objectMapper.writeValueAsString(root);
        } catch (Exception ex) {
            return responseBody;
        }
    }

    private static void maskNode(JsonNode node) {
        if (node instanceof ObjectNode objectNode) {
            List<String> names = new ArrayList<>();
            objectNode.propertyNames().forEach(names::add);
            for (String name : names) {
                JsonNode child = objectNode.get(name);
                if (child == null || child.isNull()) {
                    continue;
                }
                if (PII_FIELDS.contains(name) && child.isString()) {
                    objectNode.put(name, maskValue(name, child.asString()));
                } else {
                    maskNode(child);
                }
            }
            return;
        }
        if (node instanceof ArrayNode arrayNode) {
            for (JsonNode child : arrayNode) {
                maskNode(child);
            }
        }
    }

    public static String maskValue(String field, String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        if ("mobile".equals(field) || "phone".equals(field)) {
            return MOBILE.matcher(value).matches() ? value.substring(0, 3) + "****" + value.substring(value.length() - 4) : "****";
        }
        if ("email".equals(field) || "mail".equals(field)) {
            if (!EMAIL.matcher(value).matches()) {
                return "****";
            }
            int at = value.indexOf('@');
            return value.charAt(0) + "****" + value.substring(at);
        }
        return value.length() > 1 ? value.charAt(0) + "*".repeat(value.length() - 1) : "*";
    }

    private static Map<String, Object> paged(Integer pageNum, Integer pageSize, int defaultPage, int defaultSize) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("pageNum", pageNum != null ? pageNum : defaultPage);
        body.put("pageSize", pageSize != null ? pageSize : defaultSize);
        return body;
    }

    private static Map<String, Object> bluebookBody(String batchType, String batchScope, Integer page, Integer pageSize) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchType", batchType);
        body.put("batchScope", batchScope);
        body.put("page", page != null ? page : 1);
        body.put("pageSize", pageSize != null ? pageSize : 20);
        return body;
    }

    private static void putText(Map<String, Object> body, String key, String value) {
        if (value != null && !value.isBlank()) {
            body.put(key, value);
        }
    }

    private static void putCsv(Map<String, Object> body, String key, String csv) {
        List<String> items = OpenApiClient.splitCommaSeparated(csv);
        if (!items.isEmpty()) {
            body.put(key, items);
        }
    }

    private static List<Integer> splitInts(String csv) {
        List<Integer> values = new ArrayList<>();
        for (String item : OpenApiClient.splitCommaSeparated(csv)) {
            values.add(Integer.valueOf(item));
        }
        return values;
    }

    private static String blankToNullToken(String value) {
        return value == null || value.isBlank() ? "null" : value;
    }
}
