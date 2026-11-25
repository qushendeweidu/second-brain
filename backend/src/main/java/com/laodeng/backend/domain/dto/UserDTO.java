package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/7/26 12:04
 * @description 用户查询条件DTO类
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {

    /** 分页参数 */
    private PageDTO pageDTO;

    /** 用户名，精确匹配 */
    private String username;

    /** 用户昵称，精确匹配 */
    private String nickName;

    /** 邮箱，精确匹配 */
    private String email;

    /** 手机号，精确匹配 */
    private String phone;

    /** 用户简介关键字，模糊匹配 */
    private String bio;

    /** 用户状态：0封禁，1正常 */
    @Min(value = 0, message = "状态只能是 0 或 1")
    @Max(value = 1, message = "状态只能是 0 或 1")
    private Integer status;

    /** 角色列表，匹配其中任一角色的用户 */
    private List<String> roles;

    /** 权限列表，匹配其中任一权限的用户 */
    private List<String> permissions;

    /** 用户创建时间下界（含） */
    private LocalDateTime userCreateStartTime;

    /** 用户创建时间上界（含） */
    private LocalDateTime userCreateEndTime;

    /** 用户更新时间下界（含） */
    private LocalDateTime userUpdateStartTime;

    /** 用户更新时间上界（含） */
    private LocalDateTime userUpdateEndTime;

    /** 角色创建时间下界（含） */
    private LocalDateTime roleCreateStartTime;

    /** 角色创建时间上界（含） */
    private LocalDateTime roleCreateEndTime;

    /** 角色更新时间下界（含） */
    private LocalDateTime roleUpdateStartTime;

    /** 角色更新时间上界（含） */
    private LocalDateTime roleUpdateEndTime;
}
