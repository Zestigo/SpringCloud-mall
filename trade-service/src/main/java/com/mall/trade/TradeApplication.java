package com.mall.trade;

import com.mall.api.config.FeignLoggerConfig;
import com.mall.api.config.FeignUserInfoConfig;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;


/**
 * 交易服务启动类
 * 负责启动交易服务并配置相关组件扫描
 *
 * @EnableFeignClients：Spring Cloud提供的注解，用于开启Feign客户端功能
 * 作用：告诉Spring框架"需要识别并管理Feign客户端接口"，以便实现服务间的声明式HTTP调用
 */
@MapperScan("com.mall.trade.mapper")
@SpringBootApplication
@EnableFeignClients(
        // basePackages：指定Feign客户端接口所在的包路径
        // 说明：Spring会扫描这个包下所有被@FeignClient注解标记的接口，自动为它们创建实现类（代理对象）
        basePackages = "com.mall.api.client",

        // defaultConfiguration：指定Feign客户端的默认配置类（可以指定多个）
        // 说明：这些配置类会被应用到所有Feign客户端上（除非客户端自己单独指定了配置）
        // 这里的配置类FeignUserInfoConfig作用：class：配置Feign的请求拦截器（给请求添加用户信息头）
        defaultConfiguration = {FeignLoggerConfig.class, FeignUserInfoConfig.class}
)
public class TradeApplication {
    /**
     * 应用程序入口方法
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        // 启动Spring应用上下文，启动整个Spring Boot应用
        SpringApplication.run(TradeApplication.class, args);
    }
}