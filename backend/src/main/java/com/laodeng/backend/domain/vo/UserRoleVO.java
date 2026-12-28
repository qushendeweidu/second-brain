package com.laodeng.backend.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户角色与权限响应。
 *
 * @author laodeng
 * @description 用户角色与权限响应VO类
 */
@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserRoleVO {

    /** 用户权限记录ID */
    private String id;
    /** 关联的用户ID */
    private String userId;
    /** 角色列表 */
    private List<String> roles;
    /** 权限列表 */
    private List<String> permissions;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
