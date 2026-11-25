package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 用户创建请求。
 *
 * @author laodeng
 * @description 用户创建请求DTO类
 */
@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserCreateDTO {

    /** 用户名，不能为空且长度不超过 255 */
    @NotBlank
    @Size(max = 255)
    private String username;

    /** 密码，不能为空且长度需在 6-255 之间 */
    @NotBlank
    @Size(min = 6, max = 255)
    private String password;

    /** 用户昵称，长度不超过 255 */
    @Size(max = 255)
    private String nickName;

    /** 邮箱，需符合邮箱格式且长度不超过 255 */
    @Email
    @Size(max = 255)
    private String email;

    /** 手机号，长度不超过 255 */
    @Size(max = 255)
    private String phone;

    /** 用户简介，长度不超过 255，为空时使用默认简介 */
    @Size(max = 255)
    private String bio;

    /** 用户状态：0封禁，1正常，为空时默认为 1 */
    private Integer status;
}
