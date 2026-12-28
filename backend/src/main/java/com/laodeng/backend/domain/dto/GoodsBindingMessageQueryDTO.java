package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/12/26
 * @description 管理员按用户查询订单请求参数
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class GoodsBindingMessageQueryDTO {

    /** 买家用户 id，不能为空 */
    @NotNull(message = "用户id不能为空")
    private Long userId;

    /** 交易状态 0:待付款 1:已完成 2:已取消，不传则查询全部 */
    private Integer goodsStatus;

    /** 分页参数 */
    private PageDTO pageDTO;

}
