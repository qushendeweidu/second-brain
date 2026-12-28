package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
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
 * @description 商品创建请求参数
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class GoodsCreateDTO {

    /** 商品名称，不能为空且长度不超过 255 */
    @NotBlank(message = "商品名称不能为空")
    @Size(max = 255, message = "商品名称长度不能超过 255")
    private String name;

    /** 商品价格，不能为空且必须大于 0，最多 8 位整数、2 位小数 */
    @NotNull(message = "商品价格不能为空")
    @DecimalMin(value = "0.00", inclusive = false, message = "商品价格必须大于 0")
    @Digits(integer = 8, fraction = 2, message = "商品价格最多 8 位整数、2 位小数")
    private BigDecimal price;

    /** 商品库存数量，不能为空且必须大于 0 */
    @NotNull(message = "商品库存不能为空")
    @Min(value = 1, message = "商品库存必须大于 0")
    private Integer stock;

    /** 商品图片地址，长度不超过 255 */
    @Size(max = 255, message = "商品图片地址长度不能超过 255")
    private String image;

    /** 商品简介，长度不超过 1000 */
    @Size(max = 1000, message = "商品简介长度不能超过 1000")
    private String description;

}
