package com.laodeng.backend.config.properties;


import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/7/28 22:51
 * @description jwt相关配置类
 */

@Data
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {
    /** 短时 token 签名密钥 */
    private String accessSecret;
    /** 长时 token 签名密钥 */
    private String refreshSecret;
    /** 长时 token 有效时长 */
    private Long longExpiration;
    /** 短时 token 有效时长 */
    private Long shortExpiration;
    /** JWT 签发者标识 */
    private String issuer;
}
