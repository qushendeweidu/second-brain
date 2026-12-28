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

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/7/26 09:41
 * @description 用户权限实体类
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "user_role", autoResultMap = true)
public class UserRole {
    /** 用户权限主键ID */
    @TableId
    private Long id;
    /** 关联的用户ID */
    @TableField(value = "user_id")
    private Long userId;
    /** 角色列表，以 JSON 形式存储 */
    @TableField(value = "roles", typeHandler = JacksonTypeHandler.class)
    private List<String> roles;
    /** 权限列表，以 JSON 形式存储 */
    @TableField(value = "permissions", typeHandler = JacksonTypeHandler.class)
    private List<String> permissions;

    /** 逻辑删除标记：0 未删除，已删除时写入主键 id，由全局 logic-delete-field 识别 */
    private Long deleted;

    /** 创建时间 */
    @TableField(value = "create_time")
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time")
    private LocalDateTime updateTime;

}
