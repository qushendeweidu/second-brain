package com.laodeng.backend.domain.vo;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/8/5 23:44
 * @description 用户配置文件VO类
 */

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileVO {
    
    /** 关联的用户ID */
    private String userId;
    /** 用户昵称 */
    private String nickName;
    /** 邮箱 */
    private String email;
    /** 电话 */
    private String phone;
    /** 头像地址 */
    private String avatar;
    /** 个人简介 */
    private String bio;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;

}
