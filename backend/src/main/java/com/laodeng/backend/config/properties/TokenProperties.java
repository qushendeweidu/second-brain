package com.laodeng.backend.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author laodeng
 * @description Token 请求头名称配置，对应 token 前缀
 */
@Data
@ConfigurationProperties(prefix = "token")
public class TokenProperties {
    /** 长时Token也叫刷新Token */
    private String refresh;
    /** 短token也叫普通Token */
    private String access;
}
