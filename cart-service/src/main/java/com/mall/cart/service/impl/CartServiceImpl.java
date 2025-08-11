package com.mall.cart.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mall.api.client.ItemClient;
import com.mall.api.dto.ItemDTO;
import com.mall.cart.config.CartProperties;
import com.mall.cart.domain.dto.CartFormDTO;
import com.mall.cart.domain.po.Cart;
import com.mall.cart.domain.vo.CartVO;
import com.mall.cart.mapper.CartMapper;
import com.mall.cart.service.ICartService;
import com.mall.common.exception.BizIllegalException;
import com.mall.common.utils.BeanUtils;
import com.mall.common.utils.CollUtils;
import com.mall.common.utils.UserContext;
import io.swagger.models.auth.In;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 购物车服务实现类
 * 继承MyBatis-Plus的ServiceImpl，实现ICartService接口
 * 处理购物车相关的业务逻辑，如添加商品、查询购物车、删除商品等
 */
@Service
@RequiredArgsConstructor
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements ICartService {

    /**
     * 用于发送HTTP请求的RestTemplate工具
     */
    private final RestTemplate restTemplate;
    private final CartProperties cartProperties;
    /**
     * 服务发现客户端，用于获取服务实例信息
     */
    private final DiscoveryClient discoveryClient;

    private final ItemClient itemClient;


    /**
     * 将商品添加到购物车
     * 逻辑：检查商品是否已在购物车中，已存在则更新数量，不存在则新增
     *
     * @param cartFormDTO 包含商品ID和数量的购物车表单数据
     */
    @Override
    public void addItem2Cart(CartFormDTO cartFormDTO) {
        // 1.获取当前登录用户的ID
        Long userId = UserContext.getUser();

        // 2.判断该商品是否已存在于当前用户的购物车中
        if (checkItemExists(cartFormDTO.getItemId(), userId)) {
            // 2.1.若存在，则更新该商品的数量
            baseMapper.updateNum(cartFormDTO.getItemId(), userId);
            return;
        }

        // 2.2.若不存在，先检查购物车是否已满
        checkCartsFull(userId);

        // 3.新增购物车条目
        // 3.1.将DTO对象转换为PO对象
        Cart cart = BeanUtils.copyBean(cartFormDTO, Cart.class);
        // 3.2.设置当前用户ID
        cart.setUserId(userId);
        // 3.3.保存到数据库
        save(cart);
    }

    /**
     * 查询当前登录用户的购物车列表
     * 逻辑：查询数据库中的购物车记录，转换为VO并补充商品详情
     *
     * @return 包含商品详情的购物车VO列表
     */
    @Override
    public List<CartVO> queryMyCarts() {
        // 1.查询当前用户的购物车列表

        List<Cart> carts = lambdaQuery().eq(Cart::getUserId, UserContext.getUser()).list();

        // 若购物车为空，返回空列表
        if (CollUtils.isEmpty(carts)) {
            return CollUtils.emptyList();
        }

        // 2.将PO列表转换为VO列表
        List<CartVO> vos = BeanUtils.copyList(carts, CartVO.class);

        // 3.为VO列表补充商品详情信息（价格、库存、状态等）
        handleCartItems(vos);

        // 4.返回处理后的购物车VO列表
        return vos;
    }

    /**
     * 处理购物车VO中的商品信息
     * 逻辑：通过服务发现调用商品服务，获取商品详情并填充到VO中
     *
     * @param vos 待处理的购物车VO列表
     */
    private void handleCartItems(List<CartVO> vos) {
        // 1.提取所有商品ID，用于批量查询
        Set<Long> itemIds = vos.stream()
                .map(CartVO::getItemId)
                .collect(Collectors.toSet());
        // 方法1：nacos（服务治理）
//        // 1.1.从服务注册中心获取商品服务的实例列表
//        List<ServiceInstance> instances = discoveryClient.getInstances("item-service");
//
//        // 若没有可用的商品服务实例，直接返回
//        if (CollUtil.isEmpty(instances)) {
//            return;
//        }
//
//        // 1.2.随机选择一个商品服务实例（简单负载均衡）
//        ServiceInstance serviceInstance = instances.get(RandomUtil.randomInt(instances.size()));
//
//        // 2.调用商品服务的接口，批量查询商品信息
//        ResponseEntity<List<ItemDTO>> response = restTemplate.exchange(
//                // 构建请求URL：商品服务地址 + 接口路径
//                serviceInstance.getUri() + "/items?ids={ids}",
//                // 请求方法：GET
//                HttpMethod.GET,
//                // 请求体：无
//                null,
//                // 响应数据类型：List<ItemDTO>
//                new ParameterizedTypeReference<List<ItemDTO>>() {},
//                // 请求参数：商品ID集合（以逗号分隔）
//                Map.of("ids", CollUtil.join(itemIds, ","))
//        );
//
//        // 若请求未成功（非2xx状态码），直接返回
//        if (!response.getStatusCode().is2xxSuccessful()) {
//            return;
//        }
//        // 3.处理响应结果
//        List<ItemDTO> items = response.getBody();

        // 方法2
        List<ItemDTO> items = itemClient.queryItemByIds(itemIds);


        // 若商品信息为空，直接返回
        if (CollUtils.isEmpty(items)) {
            return;
        }

        // 3.1.将商品列表转换为Map（key：商品ID，value：商品DTO），便于快速查询
        Map<Long, ItemDTO> itemMap = items.stream()
                .collect(Collectors.toMap(ItemDTO::getId, Function.identity()));

        // 4.为每个购物车VO填充商品详情
        for (CartVO v : vos) {
            ItemDTO item = itemMap.get(v.getItemId());
            // 若商品信息不存在，跳过当前VO
            if (item == null) {
                continue;
            }
            // 填充商品最新价格
            v.setNewPrice(item.getPrice());
            // 填充商品状态
            v.setStatus(item.getStatus());
            // 填充商品库存
            v.setStock(item.getStock());
        }
    }

    /**
     * 根据商品ID集合删除购物车中的商品
     * 逻辑：根据当前用户ID和商品ID集合批量删除购物车记录
     *
     * @param itemIds 要删除的商品ID集合
     */
    @Override
    @Transactional
    public void removeByItemIds(Collection<Long> itemIds) {
        // 1.构建删除条件：当前用户ID + 商品ID集合
        QueryWrapper<Cart> queryWrapper = new QueryWrapper<Cart>();
        queryWrapper.lambda()
                .eq(Cart::getUserId, UserContext.getUser())
                .in(Cart::getItemId, itemIds);
        // 2.执行删除操作
        remove(queryWrapper);
    }

    /**
     * 检查购物车是否已满
     * 逻辑：统计当前用户的购物车商品数量，若超过限制则抛出异常
     *
     * @param userId 当前用户ID
     */
    private void checkCartsFull(Long userId) {
        // 统计当前用户的购物车商品总数
        int count = lambdaQuery().eq(Cart::getUserId, userId).count();

        // 若数量超过10，抛出购物车已满的异常
        Integer maxItemsInCart = cartProperties.getMaxItemsInCart();
        if (count >= maxItemsInCart) {
            throw new BizIllegalException(StrUtil.format("用户购物车课程不能超过{}", maxItemsInCart));
        }
    }

    /**
     * 检查商品是否已存在于购物车中
     * 逻辑：根据用户ID和商品ID查询购物车，若存在则返回true
     *
     * @param itemId 商品ID
     * @param userId 用户ID
     * @return 商品是否已存在于购物车中（true：存在，false：不存在）
     */
    private boolean checkItemExists(Long itemId, Long userId) {
        // 统计符合条件的购物车记录数量
        int count = lambdaQuery()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getItemId, itemId)
                .count();

        // 若数量大于0，说明商品已存在
        return count > 0;
    }
}