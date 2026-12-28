package com.laodeng.backend.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.concurrent.TimeUnit;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/12/28
 * @description 用户限流配置视图对象
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserRestrictVO {

    /** 限流配置ID */
    private String id;

    /** 关联用户ID */
    private String userId;

    /** 请求限制次数 */
    private Long restrictRequest;

    /** 限制时间窗口 */
    private Long windowSecond;

    /** 时间单位 */
    private TimeUnit timeUnit;

}
