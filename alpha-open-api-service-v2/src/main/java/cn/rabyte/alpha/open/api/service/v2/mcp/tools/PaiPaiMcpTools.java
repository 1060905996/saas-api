package cn.rabyte.alpha.open.api.service.v2.mcp.tools;

import cn.rabyte.alpha.open.api.service.v2.client.OpenApiClient;
import cn.rabyte.alpha.open.api.service.v2.security.McpRequestContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Service
public class PaiPaiMcpTools {

    private static final Logger log = LoggerFactory.getLogger(PaiPaiMcpTools.class);

    private static final String RECALL_TYPE_DESC =
            "数据类型，逗号分隔（不传则全类型）。可选值："
                    + "roadShow(内资纪要)、roadShow_ir(上市公司官方路演纪要)、roadShow_us(美股earnings纪要)、"
                    + "report(内资研报)、foreign_report(外资研报)、third_report(三方研报)、ann(公告库)、"
                    + "comment(券商点评)、vps(基金定期报告)、social_media(社媒)、edb(指标库)";

    private final OpenApiClient openApiClient;

    public PaiPaiMcpTools(OpenApiClient openApiClient) {
        this.openApiClient = openApiClient;
    }

    @McpTool(
            name = "hello",
            description = "健康检查：验证 API 连通性与 app-agent 鉴权是否正常"
    )
    public Mono<String> hello() {
        return executeTool("hello", Map.of(), openApiClient::hello);
    }

    @McpTool(
            name = "qa-text",
            description = "投研知识问答：向 Alpha派投研助手 PaiPai 提问，获取答案（SSE 流式，需完整呈现正文与引用来源）"
    )
    public Mono<String> qaText(
            @McpToolParam(description = "问题内容", required = true) String question,
            @McpToolParam(description = "多轮对话历史，按顺序传入历史消息列表", required = false) List<String> context,
            @McpToolParam(description = "问答模式：Flash=简单搜索问答（默认），Think=Wide Search 一问多搜一答", required = false) String mode,
            @McpToolParam(description = "是否开启联网搜索", required = false) Boolean isWebSearch,
            @McpToolParam(description = "是否开启深度推理", required = false) Boolean isDeepReasoning,
            @McpToolParam(description = "数据筛选开始日期，格式：YYYY-MM-DD", required = false) String startTime,
            @McpToolParam(description = "数据筛选结束日期，格式：YYYY-MM-DD", required = false) String endTime) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("question", question);
        params.put("context", context);
        params.put("mode", mode);
        params.put("isWebSearch", isWebSearch);
        params.put("isDeepReasoning", isDeepReasoning);
        params.put("startTime", startTime);
        params.put("endTime", endTime);
        return executeTool("qa-text", params,
                () -> openApiClient.qaText(question, context, mode, isWebSearch, isDeepReasoning, startTime, endTime));
    }

    @McpTool(
            name = "recall-knowledge",
            description = "投研知识检索（基于RAG）：获取会被送入大模型的原始底层数据，适合自行加工或构建自定义 RAG 流程"
    )
    public Mono<String> recallKnowledge(
            @McpToolParam(description = "查询问题", required = true) String query,
            @McpToolParam(description = RECALL_TYPE_DESC, required = false) String type,
            @McpToolParam(description = "是否返回截断前完整内容。true=完整内容；false=截断内容（与送入大模型一致，默认）", required = false) Boolean noCutoff,
            @McpToolParam(description = "数据筛选开始日期，格式：YYYY-MM-DD", required = false) String startTime,
            @McpToolParam(description = "数据筛选结束日期，格式：YYYY-MM-DD", required = false) String endTime) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("query", query);
        params.put("type", type);
        params.put("noCutoff", noCutoff);
        params.put("startTime", startTime);
        params.put("endTime", endTime);
        return executeTool("recall-knowledge", params,
                () -> openApiClient.recallKnowledge(query, type, noCutoff, startTime, endTime));
    }

    @McpTool(
            name = "stock-report",
            description = "获取股票公告列表：查询某只股票在交易所公开的公告列表，用于获取业绩点评所需的 stockReportId"
    )
    public Mono<String> stockReport(
            @McpToolParam(description = "股票编码，如 603380.SH", required = true) String code) {
        Map<String, Object> params = Map.of("code", code);
        return executeTool("stock-report", params, () -> openApiClient.stockReport(code));
    }

    @McpTool(
            name = "watchlist",
            description = "查看自选股列表：查询当前用户在 Alpha派 中的自选股，按分组返回"
    )
    public Mono<String> watchlist() {
        return executeTool("watchlist", Map.of(), openApiClient::watchlist);
    }

    @McpTool(
            name = "sw-industry-list",
            description = "获取申万一级行业列表：获取申万行业分类的一级行业字典（code/name），用于行业筛选、行业分析等场景"
    )
    public Mono<String> swIndustryList() {
        return executeTool("sw-industry-list", Map.of(), openApiClient::swIndustryList);
    }

    @McpTool(
            name = "da-query-inst",
            description = "金融数据自然语言查询（机构版）：按自然语言指令查询个股财务、行情、指数、基金、债券等结构化数据"
    )
    public Mono<String> daQueryInst(
            @McpToolParam(description = "自然语言查询问题，如：比亚迪的近期财报", required = true) String question) {
        Map<String, Object> params = Map.of("question", question);
        return executeTool("da-query-inst", params, () -> openApiClient.daQueryInst(question));
    }

    @McpTool(
            name = "doc-search-inst",
            description = "金融文档自然语言查询（机构版）：按自然语言指令检索研报、点评、会议纪要等金融文档"
    )
    public Mono<String> docSearchInst(
            @McpToolParam(description = "自然语言检索问题，如：检索贵州茅台近3个月的卖方点评，返回5条", required = true) String question,
            @McpToolParam(description = "是否返回源数据（默认 false）；开启后 artifacts 内文档 id 仍会被服务端剥离", required = false) Boolean needSourceData) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("question", question);
        params.put("needSourceData", needSourceData);
        return executeTool("doc-search-inst", params, () -> openApiClient.docSearchInst(question, needSourceData));
    }

    @McpTool(
            name = "search-image-chart",
            description = "搜图表：输入文本内容，根据语义从研报和公告中搜索相关图片和表格"
    )
    public Mono<String> searchImageChart(
            @McpToolParam(description = "搜索内容", required = true) String query,
            @McpToolParam(description = "来源类型代码，逗号分隔。3=内资研报，8=外资研报，6=公告，9=三方研报", required = false) String filesRange,
            @McpToolParam(description = "返回数量，范围 1-100，默认 50", required = false) Integer topk,
            @McpToolParam(description = "召回模式：both（默认）、vector_only、es_only", required = false) String recallMode,
            @McpToolParam(description = "是否使用 LLM 重排序", required = false) Boolean useLlmRank,
            @McpToolParam(description = "发布日期开始，格式：YYYY-MM-DD", required = false) String startDate,
            @McpToolParam(description = "发布日期结束，格式：YYYY-MM-DD", required = false) String endDate) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("query", query);
        params.put("filesRange", filesRange);
        params.put("topk", topk);
        params.put("recallMode", recallMode);
        params.put("useLlmRank", useLlmRank);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        return executeTool("search-image-chart", params,
                () -> openApiClient.searchImageChart(query, filesRange, topk, recallMode, useLlmRank, startDate, endDate));
    }

    @McpTool(
            name = "agent-performance-comment",
            description = "个股业绩点评（agentMode=1）：根据公司公告、业绩会路演、研报，对公司最新财务报告进行点评。需先用 stock-report 获取公告信息"
    )
    public Mono<String> agentPerformanceComment(
            @McpToolParam(description = "问题内容，如：易德龙2025年一季报业绩点评", required = true) String question,
            @McpToolParam(description = "股票编码，如 603380.SH", required = true) String stockCode,
            @McpToolParam(description = "股票名称，如 易德龙", required = true) String stockName,
            @McpToolParam(description = "报告类型，如 季报、年报", required = true) String reportType,
            @McpToolParam(description = "公告ID（从 stock-report 获取）", required = true) String stockReportId,
            @McpToolParam(description = "报告标题", required = true) String stockReportTitle,
            @McpToolParam(description = "报告期，如 2025年一季报", required = true) String stockReportPeriod,
            @McpToolParam(description = "用户关注方向", required = false) String concern) {
        Map<String, Object> body = agentBody(1, question, 0, null);
        body.put("stock", openApiClient.stockMap(stockCode, stockName));
        body.put("reportType", reportType);
        body.put("stockReportId", stockReportId);
        body.put("stockReportTitle", stockReportTitle);
        body.put("stockReportPeriod", stockReportPeriod);
        if (concern != null && !concern.isBlank()) {
            body.put("templateConcern", concern);
        }
        return executeAgent("agent-performance-comment", body);
    }

    @McpTool(
            name = "stock-one-page",
            description = "公司一页纸（agentMode=2）：基于最新公告、路演、研报、点评，对公司进行初步完整分析"
    )
    public Mono<String> stockOnePage(
            @McpToolParam(description = "问题内容，如：亿纬锂能（300014.SZ）的公司一页纸", required = true) String question,
            @McpToolParam(description = "股票编码，如 300014.SZ", required = true) String stockCode,
            @McpToolParam(description = "股票名称，如 亿纬锂能", required = true) String stockName,
            @McpToolParam(description = "语言，美股公司可选：中文、英文", required = false) String language,
            @McpToolParam(description = "自定义公司一页纸模板正文", required = false) String templateText) {
        Map<String, Object> body = agentBody(2, question, templateFlag(templateText), templateText);
        body.put("stock", openApiClient.stockMap(stockCode, stockName));
        if (language != null && !language.isBlank()) {
            body.put("language", language);
        }
        return executeAgent("stock-one-page", body);
    }

    @McpTool(
            name = "stock-survey-outline",
            description = "个股调研大纲（agentMode=3）：快速生成调研一家公司时应该问的问题清单"
    )
    public Mono<String> stockSurveyOutline(
            @McpToolParam(description = "问题内容，如：巨星科技（002444.SZ）的调研问题大纲", required = true) String question,
            @McpToolParam(description = "股票编码，如 002444.SZ", required = true) String stockCode,
            @McpToolParam(description = "股票名称，如 巨星科技", required = true) String stockName,
            @McpToolParam(description = "调研大纲中希望关注的内容要点", required = false) String templateText) {
        Map<String, Object> body = agentBody(3, question, 0, templateText);
        body.put("stock", openApiClient.stockMap(stockCode, stockName));
        return executeAgent("stock-survey-outline", body);
    }

    @McpTool(
            name = "theme-stock-pick",
            description = "主题选股（agentMode=5）：根据事件、主题、关键词筛选相关股票"
    )
    public Mono<String> themeStockPick(
            @McpToolParam(description = "选股主题描述，与 templateText 保持一致", required = true) String question,
            @McpToolParam(description = "选股主题描述，与 question 保持一致", required = true) String templateText) {
        Map<String, Object> body = agentBody(5, question, 1, templateText);
        return executeAgent("theme-stock-pick", body);
    }

    @McpTool(
            name = "stock-investment-logic",
            description = "投资逻辑（agentMode=7）：梳理一家公司近期事件，提炼投资逻辑"
    )
    public Mono<String> stockInvestmentLogic(
            @McpToolParam(description = "问题内容，如：亿纬锂能（300014.SZ）的公司投资逻辑", required = true) String question,
            @McpToolParam(description = "股票编码", required = true) String stockCode,
            @McpToolParam(description = "股票名称", required = true) String stockName,
            @McpToolParam(description = "关注的分析要点、维度、指标", required = false) String templateText,
            @McpToolParam(description = "是否仅返回最终答案，不返回中间过程", required = false) Boolean onlyAnswer) {
        Map<String, Object> body = agentBody(7, question, 0, templateText);
        body.put("stock", openApiClient.stockMap(stockCode, stockName));
        if (Boolean.TRUE.equals(onlyAnswer)) {
            body.put("onlyAnswer", true);
        }
        return executeAgent("stock-investment-logic", body);
    }

    @McpTool(
            name = "comparable-companies",
            description = "可比公司（agentMode=8）：从业务经营、产业链位置上，检索最具对标性的其他公司"
    )
    public Mono<String> comparableCompanies(
            @McpToolParam(description = "问题内容，如：比亚迪（002594.SZ）的可比公司", required = true) String question,
            @McpToolParam(description = "股票编码", required = true) String stockCode,
            @McpToolParam(description = "股票名称", required = true) String stockName,
            @McpToolParam(description = "对比过程中关注的话题，如产品参数、技术路线、估值、盈利等", required = false) String concern) {
        Map<String, Object> body = agentBody(8, question, 1, null);
        body.put("stock", openApiClient.stockMap(stockCode, stockName));
        if (concern != null && !concern.isBlank()) {
            body.put("templateConcern", concern);
        }
        return executeAgent("comparable-companies", body);
    }

    @McpTool(
            name = "view-challenge",
            description = "观点 Challenge（agentMode=9）：利用 Alpha派信息，对用户观点进行逻辑挑战，启发多角度思考"
    )
    public Mono<String> viewChallenge(
            @McpToolParam(description = "问题内容，如：Challenge该观点：小米汽车未来的增长", required = true) String question,
            @McpToolParam(description = "待 Challenge 的观点内容，与 question 中观点描述保持一致", required = true) String templateText,
            @McpToolParam(description = "关注焦点，进一步限定 Challenge 范围", required = false) String concern,
            @McpToolParam(description = "检索信息开始日期，格式：YYYY-MM-DD", required = false) String startTime,
            @McpToolParam(description = "检索信息结束日期，格式：YYYY-MM-DD", required = false) String endTime) {
        Map<String, Object> body = agentBody(9, question, 1, templateText);
        if (concern != null && !concern.isBlank()) {
            body.put("templateConcern", concern);
        }
        if (startTime != null && !startTime.isBlank()) {
            body.put("requestSelectStartTime", startTime);
        }
        if (endTime != null && !endTime.isBlank()) {
            body.put("requestSelectEndTime", endTime);
        }
        return executeAgent("view-challenge", body);
    }

    @McpTool(
            name = "industry-one-pager",
            description = "行业一页纸（agentMode=11）：基于最新公告、路演、研报、点评，对一个行业进行初步完整分析（细粒度行业通常更佳）"
    )
    public Mono<String> industryOnePager(
            @McpToolParam(description = "问题内容，如：白酒的行业一页纸", required = true) String question,
            @McpToolParam(description = "行业名称，如：白酒、新能源、半导体", required = true) String industry,
            @McpToolParam(description = "自定义行业一页纸模板正文", required = false) String templateText) {
        Map<String, Object> body = agentBody(11, question, templateFlag(templateText), templateText);
        body.put("inputIndustry", industry);
        return executeAgent("industry-one-pager", body);
    }

    @McpTool(
            name = "stock-fund-select",
            description = "个股选基（agentMode=12）：根据个股及公募基金定期报告，查找持仓个股权重最高的基金"
    )
    public Mono<String> stockFundSelect(
            @McpToolParam(description = "问题内容，自然语言描述查询条件", required = true) String question,
            @McpToolParam(description = "股票列表，每项格式 CODE:NAME，多个用逗号分隔，如 601231.SH:环旭电子,300308.SZ:中际旭创", required = true) String stockList,
            @McpToolParam(description = "报告期日期，格式：YYYY-MM-DD，如 2025-09-30", required = true) String reportDate,
            @McpToolParam(description = "基金类型：全部、主动、指数、ETF", required = true) String fundType,
            @McpToolParam(description = "是否年报：0=否（默认），1=是", required = false) Integer ifAnnual) {
        Map<String, Object> body = agentBody(12, question, 0, null);
        body.put("stockList", openApiClient.parseStockList(stockList));
        body.put("reportDate", reportDate);
        body.put("fundType", fundType);
        if (ifAnnual != null) {
            body.put("ifAnnual", ifAnnual);
        }
        return executeAgent("stock-fund-select", body);
    }

    @McpTool(
            name = "theme-fund-select",
            description = "主题选基（agentMode=13）：根据事件、主题、关键词筛选相关基金"
    )
    public Mono<String> themeFundSelect(
            @McpToolParam(description = "问题内容，如：2025三季报持有房地产的主动基金有哪些？", required = true) String question,
            @McpToolParam(description = "报告期日期，格式：YYYY-MM-DD", required = true) String reportDate,
            @McpToolParam(description = "基金类型：全部、主动、指数、ETF", required = true) String fundType,
            @McpToolParam(description = "是否年报：0=否（默认），1=是", required = false) Integer ifAnnual) {
        Map<String, Object> body = agentBody(13, question, 0, null);
        body.put("reportDate", reportDate);
        body.put("fundType", fundType);
        if (ifAnnual != null) {
            body.put("ifAnnual", ifAnnual);
        }
        return executeAgent("theme-fund-select", body);
    }

    @McpTool(
            name = "research-chart-draw",
            description = "画图（agentMode=15）：分析用户 query 并以图片方式展示调研结果"
    )
    public Mono<String> researchChartDraw(
            @McpToolParam(description = "问题内容", required = true) String question,
            @McpToolParam(description = "图片颜色 HEX，固定传两个值（主色、辅色），不含#，空格或逗号分隔，如 2A66F6 A5A8AF", required = true) String pictureColor,
            @McpToolParam(description = "图片风格：PPT风格、科普风格", required = true) String pictureStyle,
            @McpToolParam(description = "画图样式：0=仅图片（默认），1=图文", required = false) Integer source) {
        Map<String, Object> body = agentBody(15, question, 0, null);
        body.put("pictureColor", openApiClient.parsePictureColors(pictureColor));
        body.put("pictureStyle", pictureStyle);
        if (source != null) {
            body.put("source", source);
        }
        return executeAgent("research-chart-draw", body);
    }

    private static Map<String, Object> agentBody(int agentMode, String question, int template, String templateText) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("agentMode", agentMode);
        body.put("question", question);
        body.put("template", template);
        body.put("templateText", templateText != null ? templateText : "");
        return body;
    }

    private static int templateFlag(String templateText) {
        return templateText != null && !templateText.isBlank() ? 1 : 0;
    }

    private Mono<String> executeAgent(String toolName, Map<String, Object> body) {
        return executeTool(toolName, body, () -> openApiClient.stockAgent(toolName, body));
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
