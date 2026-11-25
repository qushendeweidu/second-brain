package com.laodeng.backend.config;

import com.laodeng.backend.config.properties.RedisProperties;
import com.laodeng.backend.factory.RedisTemplateFactory;
import io.lettuce.core.resource.DefaultClientResources;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/7/28 11:52
 * @description redis配置类
 */

@Log4j2
@Configuration
public class RedisConfig {
    /** 多数据源 Redis 连接配置 */
    private final RedisProperties redisProperties;
    /** Lettuce 客户端共享资源，用于统一释放线程与连接资源 */
    private final DefaultClientResources clientResources;

    @Autowired
    public RedisConfig(RedisProperties redisProperties, DefaultClientResources clientResources) {
        this.redisProperties = redisProperties;
        this.clientResources = clientResources;
    }

    /**
     * 权限校验redis库
     * @return 权限校验用的 RedisTemplate
     */
    @Bean(value = "securityRedisTemplate")
    public RedisTemplate<String, String> securityRedisTemplate() {
        RedisTemplateFactory<String> redisTemplateFactory = new RedisTemplateFactory<>(String.class);
        LettuceConnectionFactory lettuceConnectionFactory = redisTemplateFactory.createConnectionFactory(this.redisProperties.getSources().get("security"), this.clientResources);
        return redisTemplateFactory.createSecurityTemplate(lettuceConnectionFactory);
    }

    /**
     * 限流redis库
     * @return 限流用的 RedisTemplate
     */
    @Bean(value = "restrictRedisTemplate")
    public RedisTemplate<String,String> restrictRedisTemplate(){
        RedisTemplateFactory<String> redisTemplateFactory = new RedisTemplateFactory<>(String.class);
        LettuceConnectionFactory lettuceConnectionFactory = redisTemplateFactory.createConnectionFactory(this.redisProperties.getSources().get("restrict"),this.clientResources);
        return redisTemplateFactory.createSecurityTemplate(lettuceConnectionFactory) ;
    }

    /**
     * 热数据redis库
     * @return 热数据用的 RedisTemplate
     */
    @Bean(value = "hotDataRedisTemplate")
    public RedisTemplate<String, String> hotDataRedisTemplate() {
        RedisTemplateFactory<String> redisTemplateFactory = new RedisTemplateFactory<>(String.class);
        LettuceConnectionFactory lettuceConnectionFactory = redisTemplateFactory.createConnectionFactory(this.redisProperties.getSources().get("hot-data"), this.clientResources);
        return redisTemplateFactory.createTemplate(lettuceConnectionFactory);
    }

}
