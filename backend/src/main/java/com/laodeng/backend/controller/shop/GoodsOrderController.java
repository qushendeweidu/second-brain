package com.laodeng.backend.controller.shop;

import com.laodeng.backend.common.PageResult;
import com.laodeng.backend.common.R;
import com.laodeng.backend.domain.dto.GoodsBindingMessageCreateDTO;
import com.laodeng.backend.domain.dto.GoodsBindingMessageQueryDTO;
import com.laodeng.backend.domain.dto.GoodsBindingMessageUpdateDTO;
import com.laodeng.backend.domain.vo.GoodsBindingMessageVO;
import com.laodeng.backend.service.GoodsBindingMessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/12/26
 * @description 商品订单相关接口
 */

@RestController
@RequestMapping("/shop/order")
@RequiredArgsConstructor
public class GoodsOrderController {

    /** 订单业务服务 */
    private final GoodsBindingMessageService goodsBindingMessageService;

    /**
     * 买家下单，买家 id 由登录态自动填充。
     *
     * @param goodsBindingMessageCreateDTO 下单参数
     * @return 新订单 id（字符串，避免前端 JS 精度丢失）
     */
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/create")
    public R<String> createOrder(@Valid @RequestBody GoodsBindingMessageCreateDTO goodsBindingMessageCreateDTO) {
        Long orderId = this.goodsBindingMessageService.createOrder(goodsBindingMessageCreateDTO);
        return R.success(String.valueOf(orderId));
    }

    /**
     * 查询当前登录用户作为买家的全部订单，无需传入参数。
     *
     * @return 订单列表
     */
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/my")
    public R<List<GoodsBindingMessageVO>> getMyOrders() {
        return R.success(this.goodsBindingMessageService.getMyOrders());
    }

    /**
     * 按 id 查询订单详情，买家、卖家或管理员可见。
     *
     * @param id 订单 id
     * @return 订单详情
     */
    @GetMapping("/{id}")
    public R<GoodsBindingMessageVO> getOrderById(@PathVariable Long id) {
        return R.success(this.goodsBindingMessageService.getOrderVOById(id));
    }

    /**
     * 更新订单信息，仅买家本人或管理员可操作。
     *
     * @param goodsBindingMessageUpdateDTO 更新参数
     * @return 是否更新成功
     */
    @PatchMapping("/update")
    public R<Boolean> updateOrder(@Valid @RequestBody GoodsBindingMessageUpdateDTO goodsBindingMessageUpdateDTO) {
        return R.success(this.goodsBindingMessageService.updateOrder(goodsBindingMessageUpdateDTO));
    }

    /**
     * 逻辑删除订单，仅买家本人或管理员可操作。
     *
     * @param id 订单 id
     */
    @DeleteMapping("/{id}")
    public R<Void> deleteOrder(@PathVariable Long id) {
        this.goodsBindingMessageService.deleteOrder(id);
        return R.success();
    }

    /**
     * 管理员按买家用户 id 分页查询订单。
     *
     * @param goodsBindingMessageQueryDTO 查询条件与分页参数
     * @return 订单分页结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/list")
    public R<PageResult<GoodsBindingMessageVO>> listUserOrders(@Valid @RequestBody GoodsBindingMessageQueryDTO goodsBindingMessageQueryDTO) {
        return R.success(this.goodsBindingMessageService.getOrderVOByQuery(goodsBindingMessageQueryDTO));
    }

    /**
     * 管理员批量逻辑删除指定用户作为买家的全部订单。
     *
     * @param userId 买家用户 id
     * @return 被逻辑删除的订单数量
     */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/user/{userId}")
    public R<Integer> deleteUserOrders(@PathVariable Long userId) {
        return R.success(this.goodsBindingMessageService.deleteOrdersByUser(userId));
    }

}
