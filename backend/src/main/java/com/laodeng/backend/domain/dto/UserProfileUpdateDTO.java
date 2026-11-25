package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/8/6 23:41
 * @description 用户配置文件更新DTO类
 */
@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileUpdateDTO {

    /** 用户id */
    private Long userId;
    /** 用户昵称，长度不能超过 255 */
    @Size(max = 255, message = "昵称长度不能超过 255")
    private String nickName;
    /** 邮箱，需符合邮箱格式且长度不能超过 255 */
    @Email(message = "邮箱格式不正确")
    @Size(max = 255, message = "邮箱长度不能超过 255")
    private String email;
    /** 电话，长度不能超过 255 */
    @Size(max = 255, message = "电话长度不能超过 255")
    private String phone;
    /** 用户头像，地址长度不能超过 255 */
    @Size(max = 255, message = "头像地址长度不能超过 255")
    private String avatar;
    /** 用户简介，长度不能超过 255 */
    @Size(max = 255, message = "简介长度不能超过 255")
    private String bio;

}
