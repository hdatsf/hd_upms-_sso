package com.upms.gateway.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 把 URL 路径映射到前端构建产物文件。
 *
 * <p>优先读取文件系统上的构建目录（便于替换前端产物而无需重启），
 * 其次回退到打进门禁 jar 的 {@code classpath:/static/}。</p>
 */
@Component
public class SpaResourceResolver {

    private static final Logger log = LoggerFactory.getLogger(SpaResourceResolver.class);

    private final Path fileRoot;
    private final String classpathPrefix;
    private final String index;

    public SpaResourceResolver(SpaWebProperties properties) {
        this.index = normalize(properties.getIndex()) == null ? "index.html" : properties.getIndex();
        String configured = properties.getRoot() == null ? "web/dist" : properties.getRoot().trim();
        if (configured.startsWith("classpath:")) {
            this.fileRoot = null;
            this.classpathPrefix = ensureTrailingSlash(configured.substring("classpath:".length()));
        } else {
            String location = configured.startsWith("file:") ? configured.substring("file:".length()) : configured;
            this.fileRoot = resolveRoot(location);
            this.classpathPrefix = "static/";
        }
        log.info("SPA resource root: file={} classpath={} index={}",
                fileRoot, classpathPrefix, this.index);
    }

    /** 解析前端入口文件；不存在返回 null。 */
    public Resource resolveIndex() {
        return resolve(this.index);
    }

    /**
     * 解析相对 root 的资源；路径越界或文件不存在返回 null。
     */
    public Resource resolve(String relativePath) {
        String relative = normalize(relativePath);
        if (relative == null || relative.isEmpty()) {
            return null;
        }
        if (fileRoot != null) {
            Path candidate = fileRoot.resolve(relative).normalize();
            if (candidate.startsWith(fileRoot) && Files.isRegularFile(candidate)) {
                return new FileSystemResource(candidate);
            }
        }
        if (classpathPrefix != null) {
            ClassPathResource resource = new ClassPathResource(classpathPrefix + relative);
            if (resource.exists()) {
                return resource;
            }
        }
        return null;
    }

    private Path resolveRoot(String location) {
        try {
            Path configured = Paths.get(location);
            if (configured.isAbsolute()) {
                return configured.normalize();
            }
            Path cwd = Paths.get("").toAbsolutePath();
            Path candidate = cwd.resolve(location).normalize();
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
            Path parent = cwd.getParent();
            if (parent != null) {
                Path sibling = parent.resolve(location).normalize();
                if (Files.isDirectory(sibling)) {
                    return sibling;
                }
            }
            return candidate;
        } catch (RuntimeException ex) {
            log.warn("Invalid upms.web.root '{}': {}", location, ex.getMessage());
            return null;
        }
    }

    /** 去掉前导 / 并拒绝 ../、绝对路径等越界写法。 */
    static String normalize(String path) {
        if (path == null) {
            return null;
        }
        String value = path.replace('\\', '/').trim();
        while (value.startsWith("/")) {
            value = value.substring(1);
        }
        if (value.isEmpty()) {
            return "";
        }
        if (value.indexOf('\0') >= 0) {
            return null;
        }
        Path normalized;
        try {
            normalized = Paths.get(value).normalize();
        } catch (RuntimeException ex) {
            return null;
        }
        if (normalized.isAbsolute() || normalized.startsWith("..")) {
            return null;
        }
        return normalized.toString().replace('\\', '/');
    }

    private static String ensureTrailingSlash(String prefix) {
        return prefix.endsWith("/") ? prefix : prefix + "/";
    }
}
