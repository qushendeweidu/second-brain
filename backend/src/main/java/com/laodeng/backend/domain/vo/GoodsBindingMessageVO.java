package com.laodeng.backend.domain.vo;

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
 * @description 订单视图对象
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class GoodsBindingMessageVO {

    /** 订单ID，雪花算法生成的 19 位数值超出前端 Number 安全范围，以字符串返回避免精度丢失 */
    private String id;

    /** 商品ID */
    private String goodsId;

    /** 商品名称 */
    private String goodsName;

    /** 商品图片对象名 */
    private String goodsImage;

    /** 购买数量 */
    private Integer quantity;

    /** 成交单价快照 */
    private BigDecimal unitPrice;

    /** 买家收货地址 */
    private String purchaserAddress;

    /** 卖家发货地址 */
    private String sellerAddress;

    /** 买家用户ID */
    private String purchaserUserId;

    /** 卖家用户ID */
    private String sellerUserId;

    /** 交易状态 0:待付款 1:已完成 2:已取消 */
    private Integer goodsStatus;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

}
