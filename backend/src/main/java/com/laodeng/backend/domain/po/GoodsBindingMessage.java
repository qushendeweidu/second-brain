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
 * @date 2026/12/26
 * @description 商品交易记录（订单）实体类，对应 goods_binding_message 表
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "goods_binding_message")
public class GoodsBindingMessage {

    /** 订单主键ID */
    @TableId
    private Long id;

    /** 商品ID */
    @TableField("goods_id")
    private Long goodsId;

    /** 购买数量 */
    @TableField("quantity")
    private Integer quantity;

    /** 成交单价快照 */
    @TableField("unit_price")
    private BigDecimal unitPrice;

    /** 买家收货地址 */
    @TableField("purchaser_address")
    private String purchaserAddress;

    /** 卖家发货地址 */
    @TableField("seller_address")
    private String sellerAddress;

    /** 买家用户ID */
    @TableField("purchaser_user_id")
    private Long purchaserUserId;

    /** 卖家用户ID */
    @TableField("seller_user_id")
    private Long sellerUserId;

    /** 交易状态 0:待付款 1:已完成 2:已取消 */
    @TableField("goods_status")
    private Integer goodsStatus;

    /** 逻辑删除标记：0 未删除，已删除时写入主键 id，由全局 logic-delete-field 识别 */
    private Long deleted;

    /** 创建时间 */
    @TableField("create_time")
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField("update_time")
    private LocalDateTime updateTime;

}
