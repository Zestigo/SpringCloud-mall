package com.mall.api.config;

import cn.hutool.core.util.StrUtil;
import com.mall.common.utils.UserContext;
import feign.Logger;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;

@Slf4j
public class FeignUserInfoConfig {

    /**
     * 创建用户信息请求拦截器Bean
     * 该拦截器会被Feign自动识别并应用到所有Feign客户端的请求中
     *
     * @return RequestInterceptor Feign请求拦截器实例
     */
    @Bean
    public RequestInterceptor userInfoRequestInterceptor() {
        // 返回一个匿名内部类实现RequestInterceptor接口
        return new RequestInterceptor() {

            /**
             * 拦截Feign请求，添加用户信息到请求头
             *
             * @param requestTemplate Feign请求模板，用于修改请求信息
             */
            @Override
            public void apply(RequestTemplate requestTemplate) {
                // 从用户上下文获取当前用户信息
                String userInfo = UserContext.getUser().toString();

                // 检查用户信息字符串是否不为空且不是空白字符
                if (StrUtil.isNotBlank(userInfo)) {
                    // 将用户信息添加到请求头中，键为"user-info"
                    log.info("Feign传递user-info: {}", userInfo);
                    requestTemplate.header("user-info", userInfo);
                }
            }
        };
    }
}
