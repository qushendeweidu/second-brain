package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/7/28 11:59
 * @description 登陆DTO类
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginDTO {
    /** 用户名，不能为空且长度不超过 255 */
    @NotBlank(message = "用户名不能为空")
    @Size(max = 255, message = "用户名长度不能超过 255")
    private String username;
    /** 密码，不能为空且长度不超过 255 */
    @NotBlank(message = "密码不能为空")
    @Size(max = 255, message = "密码长度不能超过 255")
    private String password;
}
