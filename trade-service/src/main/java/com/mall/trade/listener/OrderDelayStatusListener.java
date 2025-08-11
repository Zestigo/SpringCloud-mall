package com.mall.trade.listener;

import cn.hutool.core.bean.BeanUtil;
import com.mall.api.client.ItemClient;
import com.mall.api.client.PayClient;
import com.mall.api.dto.OrderDetailDTO;
import com.mall.api.dto.PayOrderDTO;
import com.mall.trade.constant.MQConstants;
import com.mall.trade.domain.po.Order;
import com.mall.trade.domain.po.OrderDetail;
import com.mall.trade.service.IOrderDetailService;
import com.mall.trade.service.IOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Slf4j // Lombok注解，生成日志对象log，用于打印日志
@Component // 标识为Spring组件，使其能被Spring容器扫描并管理
@RequiredArgsConstructor // Lombok注解，生成包含final成员变量的构造函数，用于依赖注入
public class OrderDelayStatusListener {

    private final IOrderService orderService;
    private final IOrderDetailService orderDetailService;
    private final PayClient payClient;
    private final ItemClient itemClient;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(MQConstants.DELAY_EXCHANGE_NAME),
            exchange = @Exchange(MQConstants.DELAY_EXCHANGE_NAME),
            key = MQConstants.DELAY_ORDER_ROUTING_KEY
    ))
    public void listenerOrderDelayStatus(Long orderId) {
        Order order = orderService.getById(orderId);
        if (order == null || order.getStatus() != 1) {
            return;
        }

        PayOrderDTO payOrder = payClient.queryPayOrderByBizOrderNo(orderId);

        if (payOrder != null && payOrder.getStatus() == 3){
            orderService.markOrderPaySuccess(orderId);
        }else {
            // 取消/关闭订单
            orderService.cancelOrder(orderId);
            // 恢复库存
            List<OrderDetail> list = orderDetailService.lambdaQuery().eq(OrderDetail::getOrderId, order).list();
            List<OrderDetailDTO> items = BeanUtil.copyToList(list, OrderDetailDTO.class);
            itemClient.restoreStock(items);
        }
    }
}
