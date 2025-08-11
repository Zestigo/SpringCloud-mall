package com.mall.api.config;

import com.mall.api.fallback.ItemClientFallbackFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 服务降级配置类
 * 用于配置各服务客户端的降级处理Bean
 */
public class FallbackConfig {

    /**
     * 创建商品服务客户端的降级工厂Bean
     * @return 商品服务客户端降级工厂实例
     */
    @Bean
    public ItemClientFallbackFactory itemClientFallbackFactory() {
        return new ItemClientFallbackFactory();
    }
}