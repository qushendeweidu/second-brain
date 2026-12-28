package com.laodeng.backend.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.laodeng.backend.common.PageResult;
import com.laodeng.backend.domain.dto.GoodsBindingMessageCreateDTO;
import com.laodeng.backend.domain.dto.GoodsBindingMessageQueryDTO;
import com.laodeng.backend.domain.dto.GoodsBindingMessageUpdateDTO;
import com.laodeng.backend.domain.po.GoodsBindingMessage;
import com.laodeng.backend.domain.vo.GoodsBindingMessageVO;

import java.util.List;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/12/26
 * @description 商品交易记录（订单）业务层接口
 */

public interface GoodsBindingMessageService extends IService<GoodsBindingMessage> {

    /**
     * 买家下单：校验商品与库存，扣减库存后创建待付款订单
     *
     * @param goodsBindingMessageCreateDTO 下单参数
     * @return 新订单 id
     */
    Long createOrder(GoodsBindingMessageCreateDTO goodsBindingMessageCreateDTO);

    /**
     * 按 id 查询订单详情，买家、卖家或管理员可见
     *
     * @param id 订单 id
     * @return 订单视图对象
     */
    GoodsBindingMessageVO getOrderVOById(Long id);

    /**
     * 更新订单信息，仅买家本人或管理员可修改收货地址与交易状态
     *
     * @param goodsBindingMessageUpdateDTO 更新参数
     * @return 是否更新成功
     */
    boolean updateOrder(GoodsBindingMessageUpdateDTO goodsBindingMessageUpdateDTO);

    /**
     * 逻辑删除订单，仅买家本人或管理员可操作
     *
     * @param id 订单 id
     */
    void deleteOrder(Long id);

    /**
     * 管理员按买家用户 id 分页查询订单
     *
     * @param goodsBindingMessageQueryDTO 查询条件与分页参数
     * @return 订单分页结果
     */
    PageResult<GoodsBindingMessageVO> getOrderVOByQuery(GoodsBindingMessageQueryDTO goodsBindingMessageQueryDTO);

    /**
     * 管理员批量逻辑删除指定买家用户的全部订单
     *
     * @param userId 买家用户 id
     * @return 被逻辑删除的订单数量
     */
    int deleteOrdersByUser(Long userId);

    /**
     * 查询当前登录用户作为买家的全部订单
     *
     * @return 订单视图列表
     */
    List<GoodsBindingMessageVO> getMyOrders();
}
