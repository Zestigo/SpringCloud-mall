package com.mall.api.config;

import com.mall.api.client.PayClient;
import com.mall.api.dto.PayOrderDTO;
import org.springframework.cloud.openfeign.FallbackFactory;

public class PayClientFallbackConfig implements FallbackFactory<PayClient> {
    @Override
    public PayClient create(Throwable cause) {
        return new PayClient() {
            @Override
            public PayOrderDTO queryPayOrderByBizOrderNo(Long id) {
                return null;
            }
        };
    }
}