package com.mall.item.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mall.api.dto.ItemDTO;
import com.mall.item.domain.dto.OrderDetailDTO;
import com.mall.item.domain.po.Item;

import java.util.Collection;
import java.util.List;

public interface IItemService extends IService<Item> {


    List<ItemDTO> queryItemByIds(Collection<Long> ids);

    void deductStock(List<OrderDetailDTO> items);

    void restoreStock(List<OrderDetailDTO> items);
}
