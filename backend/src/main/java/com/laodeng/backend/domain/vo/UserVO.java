package com.laodeng.backend.domain.vo;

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
 * @date 2026/7/26 10:33
 * @description 用户VO类
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class UserVO{

    /** 用户ID */
    private String id;

    /** 登录账号 */
    private String username;

    /** 用户昵称 */
    private String nickName;

    /** 邮箱 */
    private String email;

    /** 电话 */
    private String phone;

    /** 用户状态：1正常，0禁用 */
    private Integer status;

    /** 头像地址 */
    private String avatar;

    /** 个人简介 */
    private String bio;

    /** 角色列表 */
    private List<String> roles;

    /** 权限列表 */
    private List<String> permissions;

    /** 用户记录创建时间 */
    private LocalDateTime userCreateTime;

    /** 用户记录更新时间 */
    private LocalDateTime userUpdateTime;

    /** 角色记录创建时间 */
    private LocalDateTime roleCreateTime;

    /** 角色记录更新时间 */
    private LocalDateTime roleUpdateTime;
}
