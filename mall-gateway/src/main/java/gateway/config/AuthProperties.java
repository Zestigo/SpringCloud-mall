package gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 认证相关配置属性类
 * 用于绑定application.yml中以"mall.auth"为前缀的配置
 */
@Data
//@Component  // 将该类注册为Spring组件，使其被容器管理
@ConfigurationProperties(prefix = "mall.auth")  // 绑定配置前缀
public class AuthProperties {
    /**
     * 需要进行认证的路径列表
     * 配置示例：mall.auth.include-paths[0]=/api/**
     */
    private List<String> includePaths;

    /**
     * 不需要进行认证的路径列表（白名单）
     * 配置示例：mall.auth.exclude-paths[0]=/api/public/**
     */
    private List<String> excludePaths;
}
