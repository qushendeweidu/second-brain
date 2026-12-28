package com.laodeng.backend.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/9/16 20:38
 * @description 商品实体类
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "goods")
public class Goods {

    /** 商品主键ID */
    @TableId
    private Long id;

    /** 商品名称 */
    @TableField("name")
    private String name;

    /** 商品价格 */
    @TableField("price")
    private BigDecimal price;

    /** 剩余库存数量 */
    @TableField("stock")
    private Integer stock;

    /** 商品图片对象名 */
    @TableField("image")
    private String image;

    /** 卖家用户ID */
    @TableField("seller_user_id")
    private Long sellerUserId;

    /** 商品简介 */
    @TableField("description")
    private String description;

    /** 商品状态 1:上架 0:下架 */
    @TableField("status")
    private Integer status;

    /** 逻辑删除标记：0 未删除，已删除时写入主键 id，由全局 logic-delete-field 识别 */
    private Long deleted;

    /** 创建时间 */
    @TableField("create_time")
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField("update_time")
    private LocalDateTime updateTime;

}
