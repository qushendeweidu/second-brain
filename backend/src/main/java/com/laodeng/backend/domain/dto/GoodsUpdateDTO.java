package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.math.BigDecimal;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/11/08
 * @description 商品更新请求参数（仅更新非空字段）
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class GoodsUpdateDTO {

    /** 商品 id，不能为空 */
    @NotNull
    private Long id;

    /** 商品名称，长度不超过 255 */
    @Size(max = 255)
    private String name;

    /** 商品价格，必须大于 0，最多 8 位整数、2 位小数 */
    @DecimalMin(value = "0.00", inclusive = false)
    @Digits(integer = 8, fraction = 2)
    private BigDecimal price;

    /** 商品库存数量，不能小于 0 */
    @Min(value = 0, message = "商品库存不能小于 0")
    private Integer stock;

    /** 商品状态 1:上架 0:下架 */
    @Min(value = 0, message = "商品状态只能为 0 或 1")
    @Max(value = 1, message = "商品状态只能为 0 或 1")
    private Integer status;

    /** 商品图片地址，长度不超过 255 */
    @Size(max = 255)
    private String image;

    /** 商品简介，长度不超过 1000 */
    @Size(max = 1000)
    private String description;

}
