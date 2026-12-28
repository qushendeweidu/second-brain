package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/11/08
 * @description 商品分页查询请求参数
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class GoodsQueryDTO {

    /** 商品名称关键字，模糊匹配 */
    @Size(max = 255, message = "查询关键字长度不能超过 255")
    private String name;

    /** 卖家用户 id，精确匹配 */
    private Long sellerUserId;

    /** 商品状态 1:上架 0:下架；不传时仅返回在售商品 */
    private Integer status;

    /** 分页参数 */
    private PageDTO pageDTO;

}
