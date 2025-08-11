package com.mall.pay.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mall.pay.domain.dto.PayApplyDTO;
import com.mall.pay.domain.dto.PayOrderFormDTO;
import com.mall.pay.domain.po.PayOrder;

public interface IPayOrderService extends IService<PayOrder> {

    String applyPayOrder(PayApplyDTO applyDTO);

    void tryPayOrderByBalance(PayOrderFormDTO payOrderFormDTO);
}
