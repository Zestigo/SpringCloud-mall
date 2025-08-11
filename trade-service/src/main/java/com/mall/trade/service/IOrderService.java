package com.mall.trade.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mall.trade.domain.dto.OrderFormDTO;
import com.mall.trade.domain.po.Order;

public interface IOrderService extends IService<Order> {

    Long createOrder(OrderFormDTO orderFormDTO);

    void markOrderPaySuccess(Long orderId);

    void cancelOrder(Long orderId);
}
