package gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 自定义全局过滤器
 * 实现 GlobalFilter 接口使其成为网关全局过滤器（对所有路由生效）
 * 实现 Ordered 接口用于指定过滤器的执行顺序
 */
@Component
public class RequestHeaderGlobalFilter implements GlobalFilter, Ordered {

    /**
     * 过滤器核心处理方法
     * 用于对请求进行拦截处理，可实现日志记录、权限验证、参数修改等功能
     *
     * @param exchange 封装了请求（ServerHttpRequest）和响应（ServerHttpResponse）的上下文对象
     * @param chain    过滤器链，用于将请求传递给下一个过滤器或目标服务
     * @return Mono<Void> 响应式编程中的返回类型，表示异步处理结果
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 从上下文对象中获取当前请求对象
        ServerHttpRequest request = exchange.getRequest();
        // 获取请求头信息（包含客户端传递的所有Header）
        HttpHeaders headers = request.getHeaders();
        // 打印请求头信息（实际开发中可根据需求替换为日志框架输出）
        System.out.println("请求头信息：" + headers);
        // 调用过滤器链的filter方法，将请求传递给下一个过滤器或目标服务
        // 这一步是过滤器链继续执行的关键，若省略则请求会被拦截终止
        return chain.filter(exchange);
    }

    /**
     * 指定过滤器的执行顺序
     * 数值越小，优先级越高（多个过滤器时会先执行）
     *
     * @return 顺序值（int类型）
     */
    @Override
    public int getOrder() {
        // 返回0表示该过滤器在全局过滤器中具有"较高优先级"
        return 2;
    }
}