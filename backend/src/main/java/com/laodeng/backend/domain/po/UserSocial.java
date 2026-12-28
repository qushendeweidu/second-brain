package com.laodeng.backend.domain.po;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/10/22 20:50
 * @description 用户第三方平台身份绑定实体类
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "user_social", autoResultMap = true)
public class UserSocial {

    /** 绑定关系主键ID */
    private Long id;

    /** 关联的用户ID */
    private Long userId;

    /** 第三方平台标识，如 github */
    private String provider;

    /** 第三方平台用户唯一标识，不会变更 */
    private String providerUid;

    /** 第三方平台用户名，仅用于展示 */
    private String providerLogin;

    /** 逻辑删除标记：0 未删除，已删除时写入主键 id，由全局 logic-delete-field 识别 */
    private Long deleted;

    /** 绑定时间 */
    private LocalDateTime createdTime;
}
