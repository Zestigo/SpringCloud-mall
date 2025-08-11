package com.mall.api.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;

@FeignClient(value = "trade-service")
public interface OrderClient {
    @PutMapping("/orders/{orderId}")
    void markOrderPaySuccess(Long orderId);

}
