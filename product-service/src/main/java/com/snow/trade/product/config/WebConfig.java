package com.snow.trade.product.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 把本地 uploads 目录映射为 /uploads/** 静态资源，供前端直接展示商品图片与视频。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${trade.upload-dir:uploads}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        // 目录必须提前存在：Path.toUri() 对不存在的路径不会补结尾斜杠，
        // 会导致资源定位拼成 uploadsxxx.jpg 而永远 404。
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
            // 目录创建失败时不阻断启动，上传接口仍会尝试创建
        }
        String location = dir.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }
}
