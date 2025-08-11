package gateway.filter;

import lombok.Data;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.OrderedGatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 自定义日志打印网关过滤器工厂
 * 功能：根据配置参数打印请求信息，支持自定义打印内容和执行顺序
 * 继承AbstractGatewayFilterFactory实现自定义网关过滤器，可在配置文件中灵活配置
 */
@Component
public class PrintAnyGatewayFilterFactory extends AbstractGatewayFilterFactory<PrintAnyGatewayFilterFactory.FilterConfig> {

    // 日志记录器，用于输出过滤日志信息
    private static final Logger logger = LoggerFactory.getLogger(PrintAnyGatewayFilterFactory.class);

    // 定义默认参数顺序常量，用于配置文件中参数的顺序映射
    // 配置文件中参数将按此顺序与FilterConfig中的字段对应
    private static final List<String> DEFAULT_PARAMETER_ORDER = List.of("param1", "param2", "param3", "filterOrder");

    /**
     * 构造方法：指定过滤器配置类
     * 调用父类构造器，传入配置类Class对象，使框架能正确解析配置
     */
    public PrintAnyGatewayFilterFactory() {
        super(FilterConfig.class);
    }

    /**
     * 核心方法：创建并返回网关过滤器实例
     * @param filterConfig 过滤器配置对象，包含从配置文件中读取的参数
     * @return 构建好的GatewayFilter实例
     */
    @Override
    public GatewayFilter apply(FilterConfig filterConfig) {
        // 使用OrderedGatewayFilter包装，实现过滤器执行顺序的控制
        // 第一个参数是实际的过滤逻辑，第二个参数是执行顺序
        return new OrderedGatewayFilter((serverExchange, filterChain) -> {
            // 打印配置参数信息，用于调试和监控
            logger.info("[PrintAnyFilter] 配置参数: param1={}, param2={}, param3={}",
                    filterConfig.getParam1(), filterConfig.getParam2(), filterConfig.getParam3());
            // 打印当前请求的路径信息
            logger.info("[PrintAnyFilter] 请求路径: {}", serverExchange.getRequest().getPath());

            // 继续执行过滤器链中的下一个过滤器
            // 这是网关过滤器的重要步骤，确保请求能继续流转
            return filterChain.filter(serverExchange);
        }, filterConfig.getFilterOrder()); // 从配置中获取执行顺序
    }

    /**
     * 过滤器配置类：封装过滤器所需的所有配置参数
     * 使用@Data注解简化getter、setter等方法的编写
     */
    @Data
    public static class FilterConfig {
        // 自定义参数1，可在配置文件中设置
        private String param1;
        // 自定义参数2，可在配置文件中设置
        private String param2;
        // 自定义参数3，可在配置文件中设置
        private String param3;
        // 过滤器执行顺序参数，默认值为1
        // 数值越小，执行优先级越高
        private int filterOrder = 1;
    }

    /**
     * 指定配置参数的顺序
     * 该方法返回的列表顺序与配置文件中参数的顺序对应
     * @return 参数顺序列表
     */
    @Override
    public List<String> shortcutFieldOrder() {
        return DEFAULT_PARAMETER_ORDER;
    }
}