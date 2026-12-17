package cn.rabyte.alpha.open.api.service.v2.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;

/**
 * MCP 服务端 Netty 线程与连接调优（WebFlux 默认使用 Reactor Netty，非 Tomcat）。
 */
@RefreshScope
@ConfigurationProperties(prefix = "paipai.server.netty")
public class McpServerNettyProperties {

    /**
     * Worker 线程数，0 表示使用 Reactor Netty 默认值（通常为 CPU 核数）。
     */
    private int workerCount;

    /**
     * IO Selector 线程数，0 表示使用 Reactor Netty 默认值。
     */
    private int ioSelectCount;

    private int connectionTimeoutSeconds = 10;

    private int idleTimeoutSeconds = 60;

    public int getWorkerCount() {
        return workerCount;
    }

    public void setWorkerCount(int workerCount) {
        this.workerCount = workerCount;
    }

    public int getIoSelectCount() {
        return ioSelectCount;
    }

    public void setIoSelectCount(int ioSelectCount) {
        this.ioSelectCount = ioSelectCount;
    }

    public int getConnectionTimeoutSeconds() {
        return connectionTimeoutSeconds;
    }

    public void setConnectionTimeoutSeconds(int connectionTimeoutSeconds) {
        this.connectionTimeoutSeconds = connectionTimeoutSeconds;
    }

    public int getIdleTimeoutSeconds() {
        return idleTimeoutSeconds;
    }

    public void setIdleTimeoutSeconds(int idleTimeoutSeconds) {
        this.idleTimeoutSeconds = idleTimeoutSeconds;
    }
}
