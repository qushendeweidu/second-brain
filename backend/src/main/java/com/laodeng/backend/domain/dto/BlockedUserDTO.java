package com.laodeng.backend.domain.dto;

import cn.hutool.core.util.ObjectUtil;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.concurrent.TimeUnit;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/8/7 22:40
 * @description 用户封禁请求DTO类
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BlockedUserDTO {
    /** 用户id，不能为空 */
    @NotNull(message = "用户id不能为空")
    private Long userId;
    /** 封禁数字(具体时间单位由时间类型决定)，永久封禁时可不传，传值时必须大于 0 */
    @Positive(message = "封禁时长必须大于 0")
    private Long blockedTime;
    /** 过期时间类型 */
    private TimeUnit timeUnit;
    /** 是否永久封禁，不能为空 */
    @NotNull(message = "是否封禁不能为空")
    private Boolean blocked;

    /**
     * 校验封禁时长与时间单位是否配套：设置了时长必须指定时间单位。
     *
     * @return 是否通过校验
     */
    @AssertTrue(message = "设置封禁时长时必须指定时间单位")
    public boolean isTimeUnitValid() {
        return ObjectUtil.isEmpty(blockedTime) || ObjectUtil.isNotEmpty(timeUnit);
    }
}
