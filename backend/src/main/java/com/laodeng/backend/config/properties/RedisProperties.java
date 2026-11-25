package com.laodeng.backend.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/7/31 14:51
 * @description redis相关配置类
 */

@Data
@ConfigurationProperties(prefix = "app.redis")
public class RedisProperties {

    /** 各业务 Redis 数据源配置，key 为数据源名称 */
    private Map<String,RedisSource> sources = new HashMap<>();

    @Data
    public static class RedisSource{
        /** Redis 服务主机地址 */
        private String host;
        /** Redis 服务端口 */
        private int port;
        /** 连接用户名 */
        private String username;
        /** 连接密码 */
        private String password;
        /** 使用的数据库编号 */
        private int database;
        /** 客户端名称，便于在客户端列表中识别连接来源 */
        private String clientName;
        /** 命令读写超时 */
        private Duration timeout;
        /** TCP 三次握手超时 */
        private Duration connectTimeout;
        /** Lettuce 连接池相关配置 */
        private Lettuce lettuce = new Lettuce();
    }

    @Data
    public static class Lettuce {
        /** 连接池配置 */
        private Pool pool = new Pool();
        /** 应用关闭时给 Lettuce 优雅释放的时间，避免丢命令 */
        private Duration shutdownTimeout;
    }

    @Data
    public static class Pool {
        /** 是否启用连接池 */
        private boolean enabled = true;
        /** 池中最大连接数 */
        private int maxActive;
        /** 最大空闲连接 */
        private int maxIdle;
        /** 最小空闲连接（保活，避免突发流量冷启动慢） */
        private int minIdle;
        /** 拿不到连接时最长等待，-1=无限等 */
        private Duration maxWait;
        /** 空闲连接驱逐扫描周期 */
        private Duration timeBetweenEvictionRuns;
    }

}
