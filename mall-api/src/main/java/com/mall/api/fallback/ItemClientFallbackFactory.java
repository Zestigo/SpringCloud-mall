package com.mall.api.fallback;

import com.mall.api.client.ItemClient;
import com.mall.api.dto.ItemDTO;
import com.mall.api.dto.OrderDetailDTO;
import com.mall.common.utils.CollUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * 商品服务客户端的降级工厂类
 * 用于在商品服务调用失败时提供降级处理逻辑
 */
@Slf4j
public class ItemClientFallbackFactory implements FallbackFactory<ItemClient> {

    /**
     * 创建商品服务客户端的降级实例
     * @param cause 导致降级的异常
     * @return 商品服务客户端的降级实现
     */
    @Override
    public ItemClient create(Throwable cause) {
        return new ItemClient() {

            /**
             * 降级实现：根据商品ID集合查询商品信息
             * 服务调用失败时返回空列表
             * @param ids 商品ID集合
             * @return 空的商品DTO列表
             */
            @Override
            public List<ItemDTO> queryItemByIds(Collection<Long> ids) {
                log.error("查询商品信息失败，商品ID: {}", ids, cause);
                return CollUtils.emptyList();
            }

            /**
             * 降级实现：扣减商品库存
             * 服务调用失败时抛出运行时异常
             * @param items 包含商品ID和数量的订单详情DTO列表
             */
            @Override
            public void deductStock(List<OrderDetailDTO> items) {
                log.error("扣减商品库存失败，订单详情: {}", items, cause);
                throw new RuntimeException("扣减商品库存失败", cause);
            }

            @Override
            public void restoreStock(List<OrderDetailDTO> items) {
                log.error("恢复商品库存失败，订单详情: {}", items, cause);
                throw new RuntimeException("恢复商品库存失败", cause);
            }
        };
    }
}