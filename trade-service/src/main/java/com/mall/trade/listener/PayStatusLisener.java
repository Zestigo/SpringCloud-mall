package com.mall.trade.listener;

import com.mall.trade.service.IOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 支付状态监听器
 * 用于监听支付服务发送的支付成功消息，并处理订单状态更新逻辑
 */
@Slf4j // Lombok注解，生成日志对象log，用于打印日志
@Component // 标识为Spring组件，使其能被Spring容器扫描并管理
@RequiredArgsConstructor // Lombok注解，生成包含final成员变量的构造函数，用于依赖注入
public class PayStatusLisener {

    /**
     * 订单服务接口
     * 用于调用订单相关的业务方法（如标记订单为支付成功）
     */
    private final IOrderService orderService;

    /**
     * 监听支付成功消息的方法
     * 通过RabbitMQ的消息队列接收支付成功通知，并触发订单状态更新
     *
     * @param orderId 订单ID，用于标识需要更新状态的订单
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "trade.pay.success.queue", durable = "true"), // 绑定的队列：名称为trade.pay.success.queue，durable=true表示队列持久化
            exchange = @Exchange(name = "pay.direct"), // 绑定的交换机：名称为pay.direct，类型默认为direct
            key = "pay.success" // 路由键：pay.success，用于匹配交换机发送的消息
    ))
    public void listenPaySuccess(Long orderId) {
        // 幂等性处理：防止重复处理同一消息
        if (orderId == null || orderId != 1) {
            log.info("订单ID无效或状态不为“待支付”，orderId:{}", orderId);
            return;
        }

        log.info("接收到支付成功消息，开始处理订单支付状态更新，orderId:{}", orderId);
        // 调用订单服务，标记订单为支付成功状态
        orderService.markOrderPaySuccess(orderId);
        log.info("订单支付状态更新完成，orderId:{}", orderId);
    }

}