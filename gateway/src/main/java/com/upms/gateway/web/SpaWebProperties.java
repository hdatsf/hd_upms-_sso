package com.upms.gateway.web;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 网关托管前端静态资源的配置。
 *
 * <p>网关是外部用户唯一入口：前端构建产物 {@code web/dist} 由网关直接提供，
 * 浏览器只访问 {@code http://<gateway>:7000}，无需再单独暴露 8000 端口。</p>
 */
@Component
@ConfigurationProperties(prefix = "upms.web")
public class SpaWebProperties {

    /** 是否由网关托管前端（默认开启）。 */
    private boolean enabled = true;

    /** 构建产物目录；相对路径依次按工作目录及其父目录解析，也可写 file:/abs/path 或 classpath:static/。 */
    private String root = "web/dist";

    /** SPA 入口文件（相对 root）。 */
    private String index = "index.html";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getRoot() {
        return root;
    }

    public void setRoot(String root) {
        this.root = root;
    }

    public String getIndex() {
        return index;
    }

    public void setIndex(String index) {
        this.index = index;
    }
}
