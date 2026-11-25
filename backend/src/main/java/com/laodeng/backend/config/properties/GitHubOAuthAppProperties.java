package com.laodeng.backend.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/10/13 00:04
 * @description GitHubOAuthApp配置类
 */

@Data
@ConfigurationProperties(prefix = "github.oauth")
public class GitHubOAuthAppProperties {

    /** GitHub OAuth 应用客户端 ID */
    private String clientId;

    /** GitHub OAuth 应用客户端密钥 */
    private String clientSecret;

    /** OAuth 授权回调地址 */
    private String redirectUri;

    /** 访问 GitHub 使用的代理主机 */
    private String proxyHost;

    /** 访问 GitHub 使用的代理端口 */
    private String proxyPort;

}
