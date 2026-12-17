package cn.rabyte.alpha.open.api.service.v2.config;

import cn.rabyte.alpha.open.api.service.v2.support.NacosConfigLogger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationFailedEvent;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * 应用启动成功/失败时输出 Nacos 配置诊断信息。
 */
@Component
public class NacosConfigDiagnostics implements ApplicationListener<ApplicationFailedEvent> {

    private static final Logger log = LoggerFactory.getLogger(NacosConfigDiagnostics.class);

    @EventListener
    public void onReady(ApplicationReadyEvent event) {
        Environment environment = event.getApplicationContext().getEnvironment();
        NacosConfigLogger.logDiagnostics(environment, "application-ready");
        log.info("[Nacos-Diag] application started successfully");
    }

    @Override
    public void onApplicationEvent(ApplicationFailedEvent event) {
        Environment environment = null;
        if (event.getApplicationContext() != null) {
            environment = event.getApplicationContext().getEnvironment();
        }
        if (environment == null) {
            log.error("[Nacos-Diag] startup failed before ApplicationContext was available, exception={}",
                    event.getException().toString());
            return;
        }
        NacosConfigLogger.logDiagnostics(environment, "application-failed");
        log.error("[Nacos-Diag] startup failed, exception={}", event.getException().toString(), event.getException());
    }
}
