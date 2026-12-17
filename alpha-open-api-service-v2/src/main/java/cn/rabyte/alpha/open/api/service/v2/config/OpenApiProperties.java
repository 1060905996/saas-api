package cn.rabyte.alpha.open.api.service.v2.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;

@RefreshScope
@ConfigurationProperties(prefix = "paipai.open-api")
public class OpenApiProperties {

    /**
     * Open API 网关前缀，例如 https://api-test.rabyte.cn/alpha
     */
    private String baseUrl = "https://api-test.rabyte.cn/alpha";

    private int connectTimeoutSeconds = 60;

    private int readTimeoutSeconds = 900;

    /**
     * Agent 轮询间隔（秒），配合 /stock/agent/template/add + status 使用。
     */
    private int agentPollIntervalSeconds = 3;

    /**
     * Agent 轮询总超时（秒），默认与 readTimeoutSeconds 对齐。
     */
    private int agentPollTimeoutSeconds = 900;

    /**
     * Slides PPT 轮询间隔（秒）。
     */
    private int slidesPollIntervalSeconds = 10;

    /**
     * Slides PPT 轮询总超时（秒）。
     */
    private int slidesPollTimeoutSeconds = 3600;

    /**
     * JSON 响应体流式拼接上限（字节）。按 chunk 读取，不受 WebClient codec 默认 256KB 限制。
     */
    private int maxInMemorySizeBytes = 16 * 1024 * 1024;

    private HttpPool httpPool = new HttpPool();

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public int getConnectTimeoutSeconds() {
        return connectTimeoutSeconds;
    }

    public void setConnectTimeoutSeconds(int connectTimeoutSeconds) {
        this.connectTimeoutSeconds = connectTimeoutSeconds;
    }

    public int getReadTimeoutSeconds() {
        return readTimeoutSeconds;
    }

    public void setReadTimeoutSeconds(int readTimeoutSeconds) {
        this.readTimeoutSeconds = readTimeoutSeconds;
    }

    public int getAgentPollIntervalSeconds() {
        return agentPollIntervalSeconds;
    }

    public void setAgentPollIntervalSeconds(int agentPollIntervalSeconds) {
        this.agentPollIntervalSeconds = agentPollIntervalSeconds;
    }

    public int getAgentPollTimeoutSeconds() {
        return agentPollTimeoutSeconds;
    }

    public void setAgentPollTimeoutSeconds(int agentPollTimeoutSeconds) {
        this.agentPollTimeoutSeconds = agentPollTimeoutSeconds;
    }

    public int getSlidesPollIntervalSeconds() {
        return slidesPollIntervalSeconds;
    }

    public void setSlidesPollIntervalSeconds(int slidesPollIntervalSeconds) {
        this.slidesPollIntervalSeconds = slidesPollIntervalSeconds;
    }

    public int getSlidesPollTimeoutSeconds() {
        return slidesPollTimeoutSeconds;
    }

    public void setSlidesPollTimeoutSeconds(int slidesPollTimeoutSeconds) {
        this.slidesPollTimeoutSeconds = slidesPollTimeoutSeconds;
    }

    public int getMaxInMemorySizeBytes() {
        return maxInMemorySizeBytes;
    }

    public void setMaxInMemorySizeBytes(int maxInMemorySizeBytes) {
        this.maxInMemorySizeBytes = maxInMemorySizeBytes;
    }

    public HttpPool getHttpPool() {
        return httpPool;
    }

    public void setHttpPool(HttpPool httpPool) {
        this.httpPool = httpPool;
    }

    public static class HttpPool {

        private int maxConnections = 500;

        private int pendingAcquireMaxCount = 2000;

        private int maxIdleTimeSeconds = 30;

        private int maxLifeTimeSeconds = 300;

        private int evictInBackgroundSeconds = 30;

        public int getMaxConnections() {
            return maxConnections;
        }

        public void setMaxConnections(int maxConnections) {
            this.maxConnections = maxConnections;
        }

        public int getPendingAcquireMaxCount() {
            return pendingAcquireMaxCount;
        }

        public void setPendingAcquireMaxCount(int pendingAcquireMaxCount) {
            this.pendingAcquireMaxCount = pendingAcquireMaxCount;
        }

        public int getMaxIdleTimeSeconds() {
            return maxIdleTimeSeconds;
        }

        public void setMaxIdleTimeSeconds(int maxIdleTimeSeconds) {
            this.maxIdleTimeSeconds = maxIdleTimeSeconds;
        }

        public int getMaxLifeTimeSeconds() {
            return maxLifeTimeSeconds;
        }

        public void setMaxLifeTimeSeconds(int maxLifeTimeSeconds) {
            this.maxLifeTimeSeconds = maxLifeTimeSeconds;
        }

        public int getEvictInBackgroundSeconds() {
            return evictInBackgroundSeconds;
        }

        public void setEvictInBackgroundSeconds(int evictInBackgroundSeconds) {
            this.evictInBackgroundSeconds = evictInBackgroundSeconds;
        }
    }
}
