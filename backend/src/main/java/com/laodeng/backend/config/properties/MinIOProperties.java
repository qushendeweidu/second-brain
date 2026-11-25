package com.laodeng.backend.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/8/3 23:33
 * @description MinIO配置类
 */

@Data
@ConfigurationProperties(prefix = "minio")
public class MinIOProperties {
    /** MinIO 服务端点地址 */
    private String endpoint;
    /** 文件对外访问地址前缀 */
    private String fileHost;
    /** 存储桶名称 */
    private String bucketName;
    /** 访问密钥 */
    private String accessKey;
    /** 密钥口令 */
    private String secretKey;
}
