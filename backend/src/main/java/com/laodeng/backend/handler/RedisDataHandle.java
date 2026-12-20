package com.laodeng.backend.handler;

import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/9/16 21:32
 * @description Redis热点数据读写处理类
 */

@Component
public class RedisDataHandle{
    /** 热点数据 Redis 操作模板 */
    private final RedisTemplate<String, Object> hotDataRedisTemplate;

    @Autowired
    public RedisDataHandle(RedisTemplate<String, Object> hotDataRedisTemplate) {
        this.hotDataRedisTemplate = hotDataRedisTemplate;
    }

    /**
     * 创建或者更新redis的数据
     * @param key 缓存的键
     * @param value 缓存的值
     * maxRetries = 3 → 首次调用 + 3次重试 = 最多4次
     * delay = 500ms，multiplier (下次重拾延迟时间的倍数)= 2.0 → 退避序列：500ms, 1000ms, 2000ms
     * jitter = 100ms → 实际延迟在 [delay±jitter] 范围内随机，防止同时重试炸掉redis
     * maxDelay = 5000ms → 上限封顶
     * includes → 只对连接/系统异常重试，序列化异常不重试
     */
    @Retryable(
            includes = {RedisConnectionFailureException.class, RedisSystemException.class},
            maxRetries = 3,
            delay = 500,
            multiplier = 2.0,
            jitter = 100,
            maxDelay = 5000,
            timeUnit = TimeUnit.MILLISECONDS
    )
    public void createOrUpdateHotData(String key, Object value) {
        createOrUpdateHotData(key,value,30,TimeUnit.SECONDS);
    }

    /**
     * 这是一个带有TTL配置的创建或者更新的方法
     * @param key 存储进redis的key
     * @param value 存储的内容
     * @param timeout 超时数字
     * @param unit 超时单位
     */
    @Retryable(
            includes = {RedisConnectionFailureException.class, RedisSystemException.class},
            maxRetries = 3,
            delay = 500,
            multiplier = 2.0,
            jitter = 100,
            maxDelay = 5000,
            timeUnit = TimeUnit.MILLISECONDS
    )
    public void createOrUpdateHotData(String key, Object value, long timeout, @NonNull TimeUnit unit) {
        this.hotDataRedisTemplate.opsForValue().set(key,value,timeout,unit);
    }

    /**
     * 删除redis中的数据
     * @param key 缓存的键
     */
    @Retryable(
            includes = {RedisConnectionFailureException.class, RedisSystemException.class},
            maxRetries = 3,
            delay = 500,
            multiplier = 2.0,
            jitter = 100,
            maxDelay = 5000,
            timeUnit = TimeUnit.MILLISECONDS
    )
    public void deleteHotData(String key) {
        this.hotDataRedisTemplate.delete(key);
    }


    /**
     * 获取数据
     * @param key 缓存的键
     * @return 缓存的值，不存在时返回 null
     */
    @Retryable(
            includes = {RedisConnectionFailureException.class, RedisSystemException.class},
            maxRetries = 3,
            delay = 500,
            multiplier = 2.0,
            jitter = 100,
            maxDelay = 5000,
            timeUnit = TimeUnit.MILLISECONDS
    )
    public Object getHotData(String key) {
        return this.hotDataRedisTemplate.opsForValue().get(key);
    }


}
