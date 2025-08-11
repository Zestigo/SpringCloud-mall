package com.mall.api.config;

import feign.Logger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Feign客户端日志配置类
 * 用于自定义Feign请求的日志输出级别，便于调试和监控HTTP请求细节
 */
@Configuration // 标识为Spring配置类，使Spring能够扫描并加载该配置
public class FeignLoggerConfig {

    /**
     * 配置Feign的日志级别
     * Feign日志级别从低到高分为：
     * - NONE：不记录任何日志（默认）
     * - BASIC：仅记录请求方法、URL、响应状态码和执行时间
     * - HEADERS：在BASIC基础上，额外记录请求和响应的头信息
     * - FULL：记录所有请求和响应的明细，包括头信息、请求体、元数据等
     *
     * @return 日志级别配置对象
     */
    @Bean
    public Logger.Level feignLoggerLevel() {
        // 设置为BASIC级别，平衡日志详细度和性能开销
        return Logger.Level.BASIC;
    }
}