package gateway.routes;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.nacos.api.config.listener.Listener;
import com.alibaba.nacos.api.exception.NacosException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionWriter;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import javax.annotation.PostConstruct;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;

/**
 * 动态路由加载器
 * 负责从Nacos配置中心监听路由配置变化并更新网关路由表
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DynamicRouteLoader {

    // Nacos配置管理器，用于获取配置服务
    private final NacosConfigManager nacosConfigManager;

    // 路由配置在Nacos中的数据ID
    private final String ROUTE_CONFIG_DATA_ID = "gateway-routes.json";

    // 路由配置在Nacos中的分组
    private final String ROUTE_CONFIG_GROUP = "DEFAULT_GROUP";

    // 路由定义写入器，用于更新网关路由表
    private final RouteDefinitionWriter routeDefinitionWriter;

    // 已加载的路由ID集合，用于更新时清理旧路由
    private final Set<String> loadedRouteIds = new HashSet<>();

    /**
     * 初始化路由配置监听器
     * 项目启动时执行，注册Nacos配置监听并加载初始路由配置
     */
    @PostConstruct
    public void initRouteConfigListener() {
        String configContent = null;
        try {
            // 从Nacos获取配置并注册监听器
            configContent = nacosConfigManager.getConfigService()
                    .getConfigAndSignListener(
                            ROUTE_CONFIG_DATA_ID,
                            ROUTE_CONFIG_GROUP,
                            // 超时时间，单位毫秒
                            5000,
                            // 配置变更监听器
                            new RouteConfigListener()
                    );
        } catch (NacosException e) {
            log.error("初始化路由配置监听器失败", e);
            throw new RuntimeException("初始化路由配置监听器失败", e);
        }

        // 首次加载配置并更新路由表
        updateRouteDefinitions(configContent);
    }

    /**
     * 路由配置监听器
     * 当Nacos中的路由配置发生变化时触发
     */
    private class RouteConfigListener implements Listener {

        /**
         * 获取执行器
         * 返回null表示使用默认执行器
         */
        @Override
        public Executor getExecutor() {
            return null;
        }

        /**
         * 接收配置变更信息
         * @param configContent 变更后的配置内容
         */
        @Override
        public void receiveConfigInfo(String configContent) {
            updateRouteDefinitions(configContent);
        }
    }

    /**
     * 更新路由定义
     * 解析配置内容并更新网关路由表
     * @param configContent 路由配置内容
     */
    private void updateRouteDefinitions(String configContent) {
        // 配置内容为空时不进行更新
        if (StrUtil.isBlank(configContent)) {
            log.warn("路由配置内容为空，不更新路由表");
            return;
        }

        log.info("监听到路由配置更新，开始更新路由表，配置内容: {}", configContent);

        try {
            // 将JSON配置解析为路由定义列表
            List<RouteDefinition> newRouteDefinitions = JSONUtil.toList(configContent, RouteDefinition.class);

            // 清除已加载的旧路由
            clearLoadedRoutes();

            // 保存新路由并记录路由ID
            for (RouteDefinition routeDefinition : newRouteDefinitions) {
                // 保存路由定义到网关
                routeDefinitionWriter.save(Mono.just(routeDefinition)).subscribe();
                // 记录已加载的路由ID
                loadedRouteIds.add(routeDefinition.getId());
            }

            log.info("路由表更新完成，共加载 {} 条路由", newRouteDefinitions.size());
        } catch (Exception e) {
            log.error("解析并更新路由配置失败，配置内容: {}", configContent, e);
        }
    }

    /**
     * 清除已加载的路由
     * 从网关中删除所有已加载的旧路由
     */
    private void clearLoadedRoutes() {
        for (String routeId : loadedRouteIds) {
            routeDefinitionWriter.delete(Mono.just(routeId)).subscribe();
        }
        loadedRouteIds.clear();
        log.info("已清除所有旧路由配置");
    }
}