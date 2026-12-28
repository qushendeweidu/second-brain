package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/12/26
 * @description 创建订单请求参数
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class GoodsBindingMessageCreateDTO {

    /** 商品 id，不能为空 */
    @NotNull(message = "商品id不能为空")
    private Long goodsId;

    /** 购买数量，不能为空且必须大于 0 */
    @NotNull(message = "购买数量不能为空")
    @Min(value = 1, message = "购买数量不能小于 1")
    @Max(value = 999999, message = "购买数量过大")
    private Integer quantity;

    /** 买家收货地址，为空时取买家资料中的第一条地址 */
    @Size(max = 255, message = "收货地址长度不能超过 255")
    private String purchaserAddress;

}
