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

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/7/26 09:41
 * @description 用户实体类
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "user")
public class User {

    /** 用户主键ID */
    @TableId
    private Long id;

    /** 用户名，全局唯一的登录账号 */
    @TableField("username")
    private String username;

    /** 登录密码，存储 BCrypt 加密后的密文 */
    @TableField("password")
    private String password;

    /** 用户状态：1正常，0禁用 */
    @TableField("status")
    private Integer status;

    /** 逻辑删除标记：0 未删除，已删除时写入主键 id，由全局 logic-delete-field 识别 */
    private Long deleted;

    /** 创建时间 */
    @TableField(value = "create_time")
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time")
    private LocalDateTime updateTime;

}
