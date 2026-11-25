package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 用户更新请求。
 *
 * @author laodeng
 * @description 用户更新请求DTO类
 */
@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateDTO {

    /** 用户 id，不能为空 */
    @NotNull(message = "用户id不能为空")
    private Long id;

    /** 用户名，长度需在 1-255 之间，为空时不更新 */
    @Size(min = 1, max = 255, message = "用户名长度需在 1-255 之间")
    private String username;

    /** 密码，长度需在 6-255 之间，为空时不更新 */
    @Size(min = 6, max = 255, message = "密码长度需在 6-255 之间")
    private String password;

    /** 用户昵称，长度不超过 255 */
    @Size(max = 255, message = "昵称长度不能超过 255")
    private String nickName;

    /** 邮箱，需符合邮箱格式且长度不超过 255 */
    @Email(message = "邮箱格式不正确")
    @Size(max = 255, message = "邮箱长度不能超过 255")
    private String email;

    /** 手机号，长度不超过 255 */
    @Size(max = 255, message = "电话长度不能超过 255")
    private String phone;

    /** 用户简介，长度不超过 255 */
    @Size(max = 255, message = "简介长度不能超过 255")
    private String bio;

    /** 用户状态：0封禁，1正常 */
    @Min(value = 0, message = "状态只能是 0 或 1")
    @Max(value = 1, message = "状态只能是 0 或 1")
    private Integer status;
}
