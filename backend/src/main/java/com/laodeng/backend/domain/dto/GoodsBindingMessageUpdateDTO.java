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
 * @description 更新订单请求参数（仅更新非空字段）
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class GoodsBindingMessageUpdateDTO {

    /** 订单 id，不能为空 */
    @NotNull(message = "订单id不能为空")
    private Long id;

    /** 买家收货地址，长度不超过 255 */
    @Size(max = 255, message = "收货地址长度不能超过 255")
    private String purchaserAddress;

    /** 交易状态 0:待付款 1:已完成 2:已取消 */
    @Min(value = 0, message = "交易状态只能为 0、1 或 2")
    @Max(value = 2, message = "交易状态只能为 0、1 或 2")
    private Integer goodsStatus;

}
