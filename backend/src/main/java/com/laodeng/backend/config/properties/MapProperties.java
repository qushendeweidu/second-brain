package com.laodeng.backend.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/11/30 23:39
 * @description
 */

@Data
@ConfigurationProperties(prefix = "app.gaode")
public class MapProperties {
    /** 协议，如 https */
    private String scheme;
    /** 主机域名，如 restapi.amap.com */
    private String host;
    /** 高德 Web 服务 Key */
    private String key;
    /** 逆地理编码路径，如 /v3/geocode/regeo */
    private String reverseMapUrl;
    /** 正地理编码路径，如 /v3/geocode/geo */
    private String mapApiUrl;

}
