package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.concurrent.TimeUnit;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/9/21 12:17
 * @description 修改用户限流配置DTO类
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserRestrictDTO {
    /**
     * 关联用户id
     */
    @NotNull(message = "用户id不能为空")
    private Long userId;
    /**
     * 限制请求次数
     */
    @NotNull(message = "限制请求次数不能为空")
    @Min(value = 1, message = "限制请求次数必须大于 0")
    private Long restrictRequest;
    /**
     * 一段限制次数请求的刷新时间
     */
    @NotNull(message = "时间窗口不能为空")
    @Min(value = 1, message = "时间窗口必须大于 0")
    private Long windowSecond;
    /**
     * 限制的时间单位
     */
    @NotNull(message = "时间单位不能为空")
    private TimeUnit timeUnit;

}
