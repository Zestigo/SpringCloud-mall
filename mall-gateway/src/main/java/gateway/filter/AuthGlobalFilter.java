package gateway.filter;

import cn.hutool.core.collection.CollUtil;
import com.mall.common.exception.UnauthorizedException;
import gateway.config.AuthProperties;
import gateway.utils.JwtTool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 全局认证过滤器
 * 作用：对请求进行JWT令牌验证，排除指定无需认证的路径
 * 实现GlobalFilter接口用于全局过滤，Ordered接口用于指定过滤顺序
 */
@Slf4j
@RequiredArgsConstructor
@Component
@EnableConfigurationProperties(AuthProperties.class)
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    /**
     * 认证配置属性，包含无需认证的路径列表等配置
     */
    private final AuthProperties authProperties;

    /**
     * JWT工具类，用于解析令牌获取用户信息
     */
    private final JwtTool jwtTool;

    /**
     * 路径匹配器，用于匹配请求路径是否在排除列表中
     */
    private final AntPathMatcher antPathMatcher = new AntPathMatcher();


    /**
     * 过滤逻辑实现
     * 1. 检查请求路径是否需要排除认证
     * 2. 对需要认证的路径，提取并验证JWT令牌
     * 3. 验证通过后将用户信息传递给下游服务
     *
     * @param exchange 包含请求和响应的上下文对象
     * @param chain    过滤器链，用于传递请求到下一个过滤器
     * @return 响应式结果Mono<Void>
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String requestPath = request.getPath().toString();

        // 1. 检查是否为排除认证的路径，是则直接放行
        if (isExclude(requestPath)) {
            log.debug("请求路径[{}]在排除认证列表中，直接放行", requestPath);
            return chain.filter(exchange);
        }

        // 2. 从请求头中获取token
        String token = getTokenFromHeader(request);
        if (token == null) {
            log.warn("请求路径[{}]未携带认证令牌", requestPath);
            return handleUnauthorized(exchange, "未携带认证令牌");
        }

        // 3. 解析token获取用户ID
        Long userId;
        try {
            userId = jwtTool.parseToken(token);
            log.debug("令牌解析成功，用户ID：{}，请求路径：{}", userId, requestPath);
        } catch (UnauthorizedException e) {
            log.warn("令牌验证失败，请求路径[{}]，原因：{}", requestPath, e.getMessage());
            return handleUnauthorized(exchange, e.getMessage());
        }

        ServerWebExchange modifiedExchange = exchange.mutate()
                .request(builder -> builder.header("user-info", userId.toString()))
                .build();

        // 5. 继续执行过滤器链
        return chain.filter(modifiedExchange);
    }

    /**
     * 检查请求路径是否在排除认证的列表中
     *
     * @param path 请求路径
     * @return true-需要排除认证，false-需要认证
     */
    private boolean isExclude(String path) {
        List<String> excludePaths = authProperties.getExcludePaths();
        if (CollUtil.isEmpty(excludePaths)) {
            return false;
        }

        for (String pattern : excludePaths) {
            if (antPathMatcher.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 从请求头中提取token（处理Bearer前缀）
     *
     * @param request 请求对象
     * @return 提取到的token，无token则返回null
     */
    private String getTokenFromHeader(ServerHttpRequest request) {
        List<String> authorizationHeaders = request.getHeaders().get("Authorization");
        if (CollUtil.isEmpty(authorizationHeaders)) {
            return null;
        }

        String authHeader = authorizationHeaders.get(0);
        // 处理Bearer token格式：Bearer <token>
        if (authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        // 兼容没有Bearer前缀的情况
        return authHeader.trim();
    }

    /**
     * 处理未授权情况，返回401状态码
     *
     * @param exchange 交换对象
     * @param message  错误信息
     * @return 响应式结果
     */
    private Mono<Void> handleUnauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        // 可以根据需要设置响应体
        response.getHeaders().add("Content-Type", "application/json;charset=UTF-8");
        return response.setComplete();
    }

    /**
     * 指定过滤器顺序，数值越小优先级越高
     *
     * @return 排序值
     */
    @Override
    public int getOrder() {
        return 0;
    }
}