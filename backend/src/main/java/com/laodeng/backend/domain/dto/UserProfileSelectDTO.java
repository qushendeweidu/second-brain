package com.laodeng.backend.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/8/5 22:53
 * @description 用户配置文件查询DTO类
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileSelectDTO {
    /** 用户 id */
    private String userId;
    /** 用户头像地址 */
    private String avatar;
    /** 用户简介 */
    private String bio;
    /** 创建时间下界 */
    private String createStartTime;
    /** 创建时间上界 */
    private String createEndTime;
    /** 更新时间下界 */
    private String updateStartTime;
    /** 更新时间上界 */
    private String updateEndTime;

}
