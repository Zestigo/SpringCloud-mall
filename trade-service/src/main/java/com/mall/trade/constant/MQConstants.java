package com.mall.trade.constant;

/**
 * 消息队列相关常量定义
 * 包含交换机、队列、路由键等常量信息
 */
public final class MQConstants {

    /**
     * 订单延迟交换机名称
     */
    public static final String DELAY_EXCHANGE_NAME = "trade.delay.direct";

    /**
     * 订单延迟队列名称
     */
    private static final String DELAY_QUEUE_NAME = "trade.delay.order.queue";

    /**
     * 订单延迟路由键
     */
    public static final String DELAY_ORDER_ROUTING_KEY = "delay.order";

}