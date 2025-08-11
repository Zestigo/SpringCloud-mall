package com.mall.cart;

import com.mall.api.config.FeignLoggerConfig;
import com.mall.api.config.FeignUserInfoConfig;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@MapperScan("com.mall.cart.mapper")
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
public class CartApplication {
    public static void main(String[] args) {
        SpringApplication.run(CartApplication.class, args);
    }

    // 启动类，可以写一些简单的配置
    @Bean
    @LoadBalanced
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }


}