package com.laodeng.backend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.laodeng.backend.annotation.HotDataEvict;
import com.laodeng.backend.common.ErrorCode;
import com.laodeng.backend.common.PageResult;
import com.laodeng.backend.domain.dto.GoodsBindingMessageCreateDTO;
import com.laodeng.backend.domain.dto.GoodsBindingMessageQueryDTO;
import com.laodeng.backend.domain.dto.GoodsBindingMessageUpdateDTO;
import com.laodeng.backend.domain.dto.PageDTO;
import com.laodeng.backend.domain.po.Goods;
import com.laodeng.backend.domain.po.GoodsBindingMessage;
import com.laodeng.backend.domain.po.UserProfile;
import com.laodeng.backend.domain.vo.GoodsBindingMessageVO;
import com.laodeng.backend.exception.ThrowUtils;
import com.laodeng.backend.handler.RedisDataHandle;
import com.laodeng.backend.mapper.GoodsBindingMessageMapper;
import com.laodeng.backend.service.GoodsBindingMessageService;
import com.laodeng.backend.service.GoodsService;
import com.laodeng.backend.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/12/26
 * @description 商品交易记录（订单）业务层实现类
 */

@Log4j2
@Service
@RequiredArgsConstructor
public class GoodsBindingMessageServiceImpl
        extends ServiceImpl<GoodsBindingMessageMapper, GoodsBindingMessage>
        implements GoodsBindingMessageService {

    /** 商品业务，用于查询商品、扣减与回补库存 */
    private final GoodsService goodsService;
    /** 用户资料业务，用于读取买卖双方地址 */
    private final UserProfileService userProfileService;
    /** 热数据缓存处理器，订单状态变化导致库存回补时清除商品详情缓存 */
    private final RedisDataHandle redisDataHandle;

    /** 商品详情缓存前缀，与 GoodsServiceImpl 保持一致 */
    private static final String GOODS_CACHE_PREFIX = "goods";
    /** 交易状态：待付款 */
    private static final int STATUS_PENDING = 0;
    /** 交易状态：已取消 */
    private static final int STATUS_CANCELLED = 2;

    /**
     * 买家下单：校验商品归属、上架状态与买家地址，原子扣减库存后创建待付款订单。
     * 成交单价取商品当前价格快照，卖家地址取卖家资料第一条地址。
     *
     * @param goodsBindingMessageCreateDTO 下单参数
     * @return 新订单 id
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @HotDataEvict(prefix = GoodsBindingMessageServiceImpl.GOODS_CACHE_PREFIX, key = "goodsBindingMessageCreateDTO.goodsId")
    public Long createOrder(GoodsBindingMessageCreateDTO goodsBindingMessageCreateDTO) {
        Long buyerUserId = getCurrentUserId();
        Goods goods = this.goodsService.getById(goodsBindingMessageCreateDTO.getGoodsId());
        ThrowUtils.throwIf(ObjectUtil.isEmpty(goods), ErrorCode.NOT_FOUND_ERROR, "商品不存在");
        ThrowUtils.throwIf(ObjectUtil.notEqual(goods.getStatus(), 1), ErrorCode.OPERATION_ERROR, "商品已下架");
        ThrowUtils.throwIf(ObjectUtil.equal(goods.getSellerUserId(), buyerUserId), ErrorCode.OPERATION_ERROR, "不能购买自己发布的商品");
        ThrowUtils.throwIf(ObjectUtil.isEmpty(goods.getPrice()), ErrorCode.OPERATION_ERROR, "商品价格异常");

        // 条件更新保证并发下不超卖：只有上架且库存足够的行才会被扣减
        boolean deducted = this.goodsService.update(new LambdaUpdateWrapper<Goods>()
                .setSql("stock = stock - {0}", goodsBindingMessageCreateDTO.getQuantity())
                .eq(Goods::getId, goods.getId())
                .eq(Goods::getStatus, 1)
                .ge(Goods::getStock, goodsBindingMessageCreateDTO.getQuantity()));
        ThrowUtils.throwIf(!deducted, ErrorCode.OPERATION_ERROR, "商品库存不足");

        UserProfile buyerProfile = getProfileOrNull(buyerUserId);
        ThrowUtils.throwIf(ObjectUtil.isEmpty(buyerProfile), ErrorCode.NOT_FOUND_ERROR, "买家资料不存在");
        List<String> buyerAddresses = getAddressList(buyerProfile);
        String purchaserAddress = resolvePurchaserAddress(goodsBindingMessageCreateDTO.getPurchaserAddress(), buyerAddresses);
        String sellerAddress = resolveSellerAddress(goods.getSellerUserId());

        GoodsBindingMessage order = new GoodsBindingMessage();
        order.setGoodsId(goods.getId());
        order.setQuantity(goodsBindingMessageCreateDTO.getQuantity());
        order.setUnitPrice(goods.getPrice());
        order.setPurchaserAddress(purchaserAddress);
        order.setSellerAddress(sellerAddress);
        order.setPurchaserUserId(buyerUserId);
        order.setSellerUserId(goods.getSellerUserId());
        order.setGoodsStatus(STATUS_PENDING);
        boolean saved = this.save(order);
        ThrowUtils.throwIf(!saved, ErrorCode.OPERATION_ERROR);
        return order.getId();
    }

    /**
     * 按 id 查询订单详情，买家、卖家或管理员可见。
     *
     * @param id 订单 id
     * @return 订单视图对象
     */
    @Override
    public GoodsBindingMessageVO getOrderVOById(Long id) {
        GoodsBindingMessage order = getExistingOrder(id);
        Long currentUserId = getCurrentUserId();
        boolean visible = ObjectUtil.equal(order.getPurchaserUserId(), currentUserId)
                || ObjectUtil.equal(order.getSellerUserId(), currentUserId)
                || isAdmin();
        ThrowUtils.throwIf(!visible, ErrorCode.NO_AUTH_ERROR);
        return toVOList(List.of(order)).get(0);
    }

    /**
     * 更新订单信息：买家本人或管理员可修改收货地址与交易状态。
     * 交易状态首次改为已取消时回补商品库存并清除商品详情缓存，已取消订单不可恢复。
     *
     * @param goodsBindingMessageUpdateDTO 更新参数
     * @return 是否更新成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateOrder(GoodsBindingMessageUpdateDTO goodsBindingMessageUpdateDTO) {
        GoodsBindingMessage existing = getExistingOrder(goodsBindingMessageUpdateDTO.getId());
        checkBuyerOrAdmin(existing);

        boolean hasAddress = ObjectUtil.isNotEmpty(goodsBindingMessageUpdateDTO.getPurchaserAddress());
        boolean hasStatus = ObjectUtil.isNotEmpty(goodsBindingMessageUpdateDTO.getGoodsStatus());
        ThrowUtils.throwIf(!hasAddress && !hasStatus, ErrorCode.PARAMS_EMPTY_ERROR);

        LambdaUpdateWrapper<GoodsBindingMessage> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(GoodsBindingMessage::getId, existing.getId());
        if (hasAddress) {
            ThrowUtils.throwIf(CharSequenceUtil.isBlank(goodsBindingMessageUpdateDTO.getPurchaserAddress()),
                    ErrorCode.PARAMS_ERROR, "收货地址不能为空");
            updateWrapper.set(GoodsBindingMessage::getPurchaserAddress, goodsBindingMessageUpdateDTO.getPurchaserAddress());
        }
        if (hasStatus) {
            Integer currentStatus = existing.getGoodsStatus();
            Integer targetStatus = goodsBindingMessageUpdateDTO.getGoodsStatus();
            boolean currentCancelled = ObjectUtil.equal(currentStatus, STATUS_CANCELLED);
            boolean targetCancelled = ObjectUtil.equal(targetStatus, STATUS_CANCELLED);
            ThrowUtils.throwIf(currentCancelled && !targetCancelled, ErrorCode.OPERATION_ERROR, "已取消的订单不可恢复");
            if (targetCancelled && !currentCancelled) {
                // 首次取消回补库存；商品已被逻辑删除时条件更新不会命中，忽略即可
                boolean restocked = this.goodsService.update(new LambdaUpdateWrapper<Goods>()
                        .setSql("stock = stock + {0}", existing.getQuantity())
                        .eq(Goods::getId, existing.getGoodsId()));
                if (restocked) {
                    this.redisDataHandle.deleteHotData(GOODS_CACHE_PREFIX + ":" + existing.getGoodsId());
                }
            }
            updateWrapper.set(GoodsBindingMessage::getGoodsStatus, targetStatus);
        }
        boolean updated = this.update(updateWrapper);
        ThrowUtils.throwIf(!updated, ErrorCode.OPERATION_ERROR);
        return true;
    }

    /**
     * 逻辑删除订单，仅买家本人或管理员可操作。
     *
     * @param id 订单 id
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrder(Long id) {
        GoodsBindingMessage existing = getExistingOrder(id);
        checkBuyerOrAdmin(existing);
        boolean removed = this.removeById(id);
        ThrowUtils.throwIf(!removed, ErrorCode.OPERATION_ERROR);
    }

    /**
     * 管理员按买家用户 id 分页查询订单，按创建时间倒序。
     *
     * @param goodsBindingMessageQueryDTO 查询条件与分页参数
     * @return 订单分页结果
     */
    @Override
    public PageResult<GoodsBindingMessageVO> getOrderVOByQuery(GoodsBindingMessageQueryDTO goodsBindingMessageQueryDTO) {
        PageDTO pageDTO = goodsBindingMessageQueryDTO.getPageDTO();
        long pageNum = ObjectUtil.isEmpty(pageDTO)
                || ObjectUtil.isEmpty(pageDTO.getPageNum())
                || pageDTO.getPageNum() < 1
                || pageDTO.getPageNum() > 100
                ? 1 : pageDTO.getPageNum();
        long pageSize = ObjectUtil.isEmpty(pageDTO)
                || ObjectUtil.isEmpty(pageDTO.getPageSize())
                || pageDTO.getPageSize() < 1
                || pageDTO.getPageSize() > 100
                ? 10 : pageDTO.getPageSize();

        LambdaQueryWrapper<GoodsBindingMessage> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(GoodsBindingMessage::getPurchaserUserId, goodsBindingMessageQueryDTO.getUserId())
                .eq(ObjectUtil.isNotEmpty(goodsBindingMessageQueryDTO.getGoodsStatus()),
                        GoodsBindingMessage::getGoodsStatus, goodsBindingMessageQueryDTO.getGoodsStatus())
                .orderByDesc(GoodsBindingMessage::getCreateTime);

        Page<GoodsBindingMessage> page = this.page(new Page<>(pageNum, pageSize), queryWrapper);
        return PageResult.of(toVOList(page.getRecords()), page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 管理员批量逻辑删除指定买家用户的全部订单。
     *
     * @param userId 买家用户 id
     * @return 被逻辑删除的订单数量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteOrdersByUser(Long userId) {
        ThrowUtils.throwIf(ObjectUtil.isEmpty(userId), ErrorCode.PARAMS_EMPTY_ERROR);
        return this.baseMapper.delete(new LambdaQueryWrapper<GoodsBindingMessage>()
                .eq(GoodsBindingMessage::getPurchaserUserId, userId));
    }

    /**
     * 查询当前登录用户作为买家的全部订单，按创建时间倒序。
     *
     * @return 订单视图列表
     */
    @Override
    public List<GoodsBindingMessageVO> getMyOrders() {
        Long buyerUserId = getCurrentUserId();
        List<GoodsBindingMessage> orders = this.list(new LambdaQueryWrapper<GoodsBindingMessage>()
                .eq(GoodsBindingMessage::getPurchaserUserId, buyerUserId)
                .orderByDesc(GoodsBindingMessage::getCreateTime));
        return toVOList(orders);
    }

    /**
     * 获取存在的订单，不存在则抛异常。
     *
     * @param id 订单 id
     * @return 订单实体
     */
    private GoodsBindingMessage getExistingOrder(Long id) {
        ThrowUtils.throwIf(ObjectUtil.isEmpty(id), ErrorCode.PARAMS_EMPTY_ERROR);
        GoodsBindingMessage order = this.getById(id);
        ThrowUtils.throwIf(ObjectUtil.isEmpty(order), ErrorCode.NOT_FOUND_ERROR, "订单不存在");
        return order;
    }

    /**
     * 按用户 id 查询用户资料，不存在时返回 null。
     *
     * @param userId 用户 id
     * @return 用户资料实体或 null
     */
    private UserProfile getProfileOrNull(Long userId) {
        return this.userProfileService.getOne(new LambdaQueryWrapper<UserProfile>()
                .eq(UserProfile::getUserId, userId));
    }

    /**
     * 提取用户资料中的地址列表副本，字段为空时返回空列表。
     *
     * @param userProfile 用户资料实体
     * @return 地址列表
     */
    private List<String> getAddressList(UserProfile userProfile) {
        return ObjectUtil.isEmpty(userProfile.getAddresses())
                ? new ArrayList<>()
                : new ArrayList<>(userProfile.getAddresses());
    }

    /**
     * 解析买家收货地址：传入时必须属于买家已保存的地址列表，未传时取第一条地址。
     *
     * @param purchaserAddress 请求传入的收货地址
     * @param buyerAddresses   买家已保存的地址列表
     * @return 最终使用的收货地址
     */
    private String resolvePurchaserAddress(String purchaserAddress, List<String> buyerAddresses) {
        if (ObjectUtil.isNotEmpty(purchaserAddress)) {
            ThrowUtils.throwIf(!buyerAddresses.contains(purchaserAddress), ErrorCode.PARAMS_ERROR, "收货地址不在您的地址列表中");
            return purchaserAddress;
        }
        ThrowUtils.throwIf(ObjectUtil.isEmpty(buyerAddresses), ErrorCode.PARAMS_ERROR, "请先在个人中心添加收货地址");
        return buyerAddresses.get(0);
    }

    /**
     * 解析卖家发货地址：取卖家资料第一条地址，卖家资料不存在或无地址时返回 null。
     *
     * @param sellerUserId 卖家用户 id
     * @return 卖家发货地址或 null
     */
    private String resolveSellerAddress(Long sellerUserId) {
        UserProfile sellerProfile = getProfileOrNull(sellerUserId);
        if (ObjectUtil.isEmpty(sellerProfile)) {
            return null;
        }
        List<String> sellerAddresses = getAddressList(sellerProfile);
        return ObjectUtil.isEmpty(sellerAddresses) ? null : sellerAddresses.get(0);
    }

    /**
     * 批量将订单实体转为视图对象，并补充商品名称与图片。
     *
     * @param orders 订单实体列表
     * @return 订单视图列表
     */
    private List<GoodsBindingMessageVO> toVOList(List<GoodsBindingMessage> orders) {
        if (ObjectUtil.isEmpty(orders)) {
            return new ArrayList<>();
        }
        List<Long> goodsIds = orders.stream()
                .map(GoodsBindingMessage::getGoodsId)
                .filter(ObjectUtil::isNotEmpty)
                .distinct()
                .toList();
        Map<Long, Goods> goodsMap = new HashMap<>();
        if (ObjectUtil.isNotEmpty(goodsIds)) {
            this.goodsService.listByIds(goodsIds).forEach(goods -> goodsMap.put(goods.getId(), goods));
        }
        List<GoodsBindingMessageVO> result = new ArrayList<>(orders.size());
        for (GoodsBindingMessage order : orders) {
            GoodsBindingMessageVO vo = BeanUtil.copyProperties(order, GoodsBindingMessageVO.class);
            // id 类字段统一转字符串返回，避免前端 JS 精度丢失
            vo.setId(ObjectUtil.isEmpty(order.getId()) ? null : String.valueOf(order.getId()));
            vo.setGoodsId(ObjectUtil.isEmpty(order.getGoodsId()) ? null : String.valueOf(order.getGoodsId()));
            vo.setPurchaserUserId(ObjectUtil.isEmpty(order.getPurchaserUserId()) ? null : String.valueOf(order.getPurchaserUserId()));
            vo.setSellerUserId(ObjectUtil.isEmpty(order.getSellerUserId()) ? null : String.valueOf(order.getSellerUserId()));
            Goods goods = goodsMap.get(order.getGoodsId());
            if (ObjectUtil.isNotEmpty(goods)) {
                vo.setGoodsName(goods.getName());
                vo.setGoodsImage(goods.getImage());
            }
            result.add(vo);
        }
        return result;
    }

    /**
     * 从 Spring Security 上下文获取当前登录用户 id（由 JWT 过滤器写入 principal）。
     *
     * @return 当前用户 id
     */
    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        ThrowUtils.throwIf(auth == null || !(auth.getPrincipal() instanceof Long), ErrorCode.NOT_LOGIN_ERROR);
        return (Long) auth.getPrincipal();
    }

    /**
     * 判断当前登录用户是否拥有 ADMIN 角色。
     *
     * @return 是否管理员
     */
    private boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> ObjectUtil.equal("ROLE_ADMIN", authority));
    }

    /**
     * 校验当前登录用户是否为买家本人或管理员。
     *
     * @param order 订单实体
     */
    private void checkBuyerOrAdmin(GoodsBindingMessage order) {
        Long currentUserId = getCurrentUserId();
        ThrowUtils.throwIf(
                ObjectUtil.notEqual(order.getPurchaserUserId(), currentUserId) && !isAdmin(),
                ErrorCode.NO_AUTH_ERROR);
    }
}
