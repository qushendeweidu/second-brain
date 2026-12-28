package com.laodeng.backend.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/8/5 23:01
 * @description 用户配置文件类
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "user_profile", autoResultMap = true)
public class UserProfile {
    /** 用户资料主键ID */
    @TableId
    private Long id;
    /** 关联的用户ID */
    @TableField("user_id")
    private Long userId;
    /** 用户昵称 */
    @TableField("nickname")
    private String nickName;
    /** 邮箱 */
    @TableField("email")
    private String email;
    /** 电话 */
    @TableField("phone")
    private String phone;
    /** 头像地址 */
    @TableField("avatar")
    private String avatar;
    /** 个人简介 */
    @TableField("bio")
    private String bio;
    /** 收货地址列表，以 JSON 形式存储 */
    @TableField(value = "address", typeHandler = JacksonTypeHandler.class)
    private List<String> addresses;
    /** 逻辑删除标记：0 未删除，已删除时写入主键 id，由全局 logic-delete-field 识别 */
    private Long deleted;
    /** 创建时间 */
    @TableField("create_time")
    private LocalDateTime createTime;
    /** 更新时间 */
    @TableField("update_time")
    private LocalDateTime updateTime;

}
