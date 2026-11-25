package com.laodeng.backend.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/10/31 22:13
 * @description 用户身份类插入DTO类
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserSocialInsertDTO {

    /** 关联用户 id */
    private Long userId;

    /** 第三方平台标识，如 github */
    private String provider;

    /** 第三方平台用户唯一 id */
    private String providerUid;

    /** 第三方平台用户登录名 */
    private String providerLogin;
}
