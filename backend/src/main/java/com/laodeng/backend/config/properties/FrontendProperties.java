package com.laodeng.backend.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/8/2 19:29
 * @description 前端相关配置类
 */

@Data
@ConfigurationProperties(prefix = "frontend")
public class FrontendProperties {

    /** 允许跨域访问的前端地址 */
    private String url;

    /** 跨域预检请求结果的缓存时长（秒） */
    private Long maxAge;
}
