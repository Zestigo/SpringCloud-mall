package com.mall.common.config;

import com.mall.common.interceptors.UserInfoInterceptors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


/**
 * Spring MVC配置类
 * 用于配置WebMvc相关组件，如拦截器、视图解析器、资源处理器等
 * 该类是整个应用的MVC层核心配置点之一
 */
@Configuration
// 标识该类为Spring配置类，Spring容器启动时会自动扫描并加载该类
// 相当于传统Spring中的xml配置文件
@ConditionalOnClass(DispatcherServlet.class)
// 条件注解：仅当DispatcherServlet类存在于类路径时才生效
// 主要用于区分Web环境和非Web环境，避免在非Web环境下加载无效配置
// 在Spring Cloud Gateway等非Servlet环境中，该配置将不会生效
// 注意：在微服务架构中，需要确保各个微服务模块能扫描到该配置类所在的包路径
// DispatcherServlet是Spring MVC的核心控制器，负责接收所有HTTP请求并分发到相应的处理器
public class MvcConfig implements WebMvcConfigurer {
    // 实现WebMvcConfigurer接口，获得Spring MVC的自定义配置能力
    // 接口中定义了一系列用于配置MVC的方法，通过重写这些方法实现定制化

    /**
     * 注册拦截器
     * 重写WebMvcConfigurer接口的addInterceptors方法，向Spring MVC注册自定义拦截器
     * 拦截器可以在请求处理前、处理后、视图渲染后等时机执行特定逻辑
     * @param registry 拦截器注册器对象，用于管理所有拦截器的注册信息
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 向注册器中添加用户信息拦截器
        // 这里通过new UserInfoInterceptors()创建拦截器实例并注册，使其在Spring MVC中生效
        // 注册后，该拦截器将对所有请求生效（除非通过addPathPatterns/excludePathPatterns指定路径规则）
        registry.addInterceptor(new UserInfoInterceptors());

        // 补充说明：如果需要指定拦截路径和排除路径，可以这样写：
        // registry.addInterceptor(new UserInfoInterceptors())
        //         .addPathPatterns("/**")  // 拦截所有路径
        //         .excludePathPatterns("/login", "/register");  // 排除登录和注册路径
    }
}