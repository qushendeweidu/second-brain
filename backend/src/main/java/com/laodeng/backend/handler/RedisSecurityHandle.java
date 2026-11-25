package com.laodeng.backend.handler;

import cn.hutool.core.util.ObjectUtil;
import com.laodeng.backend.common.ErrorCode;
import com.laodeng.backend.exception.BusinessException;
import com.laodeng.backend.exception.ThrowUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/7/31 17:54
 * @description Redis安全令牌处理类
 */

@Component
public class RedisSecurityHandle {
    /** 安全令牌专用的 Redis 模板 */
    private final RedisTemplate<String,String> securityRedisTemplate;
    /** 限流数据专用的 Redis 模板 */
    private final RedisTemplate<String,String> restrictRedisTemplate;
    /** 原子写入安全令牌的 Lua 脚本 */
    private static final DefaultRedisScript<Long> CREATE_SECURITY_KEY_SCRIPT = new DefaultRedisScript<>();
    /** 原子计数限流的 Lua 脚本 */
    private static final DefaultRedisScript<Long> USER_RESTRICT_KEY_SCRIPT = new DefaultRedisScript<>();
    /** 原子读取并删除安全令牌的 Lua 脚本 */
    private static final DefaultRedisScript<String> GET_AND_DELETE = new DefaultRedisScript<>();
    /** 用户被封禁时存储的标记值 */
    private static final String BLOCKED_FLAG = "0";
    /** 安全令牌默认有效期（天） */
    private static final long DEFAULT_TTL_DAYS = 30;

    static {
        //使用内置的Lua语言实现操作原子性
        CREATE_SECURITY_KEY_SCRIPT.setScriptText(
                """
                         local current = redis.call('GET', KEYS[1])
                         if current == ARGV[1] then
                             return 0
                         end
                         redis.call('SET', KEYS[1], ARGV[2], 'EX', ARGV[3])
                         return 1
                        """);
        CREATE_SECURITY_KEY_SCRIPT.setResultType(Long.class);

        USER_RESTRICT_KEY_SCRIPT.setScriptText(
                """
                        local key = KEYS[1]
                        local limit = tonumber(ARGV[1])
                        local window = tonumber(ARGV[2])
                        
                        local current = redis.call('INCR', key)
                        redis.call('EXPIRE', key, window)
                        
                        if current > limit then
                            return 0
                        else
                            return 1
                        end
                        """
        );
        USER_RESTRICT_KEY_SCRIPT.setResultType(Long.class);
        
        GET_AND_DELETE.setScriptText(
                """
                        local value = redis.call('GET', KEYS[1])
                        if value then
                            redis.call('DEL', KEYS[1])
                        end
                        return value
                        """
        );
        GET_AND_DELETE.setResultType(String.class);

    }

    @Autowired
    public RedisSecurityHandle(
            @Qualifier("securityRedisTemplate") RedisTemplate<String, String> securityRedisTemplate,
            @Qualifier("restrictRedisTemplate") RedisTemplate<String, String> restrictRedisTemplate) {
        this.securityRedisTemplate = securityRedisTemplate;
        this.restrictRedisTemplate = restrictRedisTemplate;
    }


    /**
     * 原子地读取并删除安全令牌
     * @param key 安全令牌的业务键
     * @return 读取到的令牌值
     */
    public String deleteAndGetSecurityKey(String key){
        key = decorateKey(key);
        String resultValue = this.restrictRedisTemplate.execute(
                GET_AND_DELETE,
                List.of(key)
        );
        ThrowUtils.throwIf(ObjectUtil.isEmpty(resultValue),ErrorCode.NOT_FOUND_ERROR);
        return resultValue;
    }

    /**
     * 创建安全令牌
     * @param key 安全令牌的业务键
     * @param value 令牌值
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
    public void createOrUpdateSecurityKey(String key, String value) {
        createOrUpdateSecurityKey(key, value, DEFAULT_TTL_DAYS, TimeUnit.DAYS);
    }

    /**
     * 限流用户的Token的方法
     * @param key 限流的业务键
     * @param limit 时间窗口内允许的最大请求次数
     * @param window 计数时间窗口大小
     * @param timeUnit 计数时间窗口的时间单位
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
    public void restrictUserToken(String key, long limit, long window, TimeUnit timeUnit){
        long seconds = Math.max(1,timeUnit.toSeconds(window)); // 将当前过期时间通过时间类型转化成秒
        seconds += ThreadLocalRandom.current().nextLong(0,10);
        key = decorateRestictKey(key); // 包装传入的key
        long result = this.restrictRedisTemplate.execute(
                USER_RESTRICT_KEY_SCRIPT,
                List.of(key),
                String.valueOf(limit),
                String.valueOf(seconds)
        );
        ThrowUtils.throwIf(result == 0L ,ErrorCode.USER_RESTRICTED); // 如果结果是0则表示已经超过限制流量
    }

    /**
     * 创建令牌时修改过期时间
     * @param key 安全令牌的业务键
     * @param value 令牌值
     * @param ttl 有效期大小
     * @param timeUnit 有效期的时间单位
     */
    @Retryable(
            includes = {BusinessException.class},
            maxRetries = 3,
            delay = 500,
            multiplier = 2.0,
            jitter = 100,
            maxDelay = 5000,
            timeUnit = TimeUnit.MILLISECONDS
    )
    public void createOrUpdateSecurityKey(String key, String value, long ttl, TimeUnit timeUnit) {
        key = decorateKey(key);
        long seconds = Math.max(1, timeUnit.toSeconds(ttl));
        seconds += ThreadLocalRandom.current().nextLong(0,10);
        long result = this.securityRedisTemplate.execute(
                CREATE_SECURITY_KEY_SCRIPT,
                List.of(key),
                BLOCKED_FLAG,   // ARGV[1]
                value,   // ARGV[2]
                String.valueOf(seconds));    // ARGV[3]
        ThrowUtils.throwIf(result == 0, ErrorCode.USER_BLOCKED);
    }

    /**
     * 删除安全令牌
     * @param key 安全令牌的业务键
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
    public void deleteSecurityKey(String key) {
        key = decorateKey(key);
        this.securityRedisTemplate.delete(key);
    }

    /**
     * 获取安全令牌
     * @param key 安全令牌的业务键
     * @return 令牌值，不存在时返回 null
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
    public String getSecurityKey(String key) {
        key = decorateKey(key);
        return this.securityRedisTemplate.opsForValue().get(key);
    }

    /**
     * 验证安全令牌
     * @param key 安全令牌的业务键
     * @return 令牌是否存在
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
    public Boolean checkSecurityKey(String key) {
        key = decorateKey(key);
        return this.securityRedisTemplate.hasKey(key);
    }

    /**
     * 修饰key
     * @param key
     * @return 修改之后的key
     */
    private String decorateKey(String key) {
        return "user:" + key + ":key";
    }

    /**
     * 修饰限流key
     * @param key
     * @return 修改之后的限流key
     */
    private String decorateRestictKey(String key) {
        return "restrict:" + key + ":count";
    }

}
