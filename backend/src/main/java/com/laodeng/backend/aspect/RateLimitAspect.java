package com.laodeng.backend.aspect;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.laodeng.backend.annotation.RateLimit;
import com.laodeng.backend.domain.po.UserRestrict;
import com.laodeng.backend.handler.RedisSecurityHandle;
import com.laodeng.backend.service.UserRestrictService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/11/2 15:45
 * @description 请求限流切面类
 */

@Aspect
@Component
@Log4j2
@RequiredArgsConstructor
public class RateLimitAspect {

    /** 用户限流配置服务 */
    private final UserRestrictService userRestrictService;
    /** Redis 安全操作处理器，负责窗口计数 */
    private final RedisSecurityHandle redisSecurityHandle;


    /**
     * 环绕拦截限流注解方法，按用户维度进行窗口限流
     *
     * @param proceedingJoinPoint 目标方法执行点
     * @param rateLimit 限流注解配置
     * @return 目标方法返回值
     * @throws Throwable 目标方法执行异常
     */
    @Around("@annotation(rateLimit)")
    public Object rateLimitHandle(ProceedingJoinPoint proceedingJoinPoint, RateLimit rateLimit) throws Throwable {
    Long userId = currentUserId();
        if (ObjectUtil.isNotEmpty(userId)) {
        UserRestrict restrict = this.userRestrictService.getOne(
                new LambdaQueryWrapper<UserRestrict>().eq(UserRestrict::getUserId, userId));
        if (ObjectUtil.isNotEmpty(restrict)) {
            try {
                // 超限时内部抛 BusinessException(40208)，交给全局异常处理器返回标准 R
                this.redisSecurityHandle.restrictUserToken(
                        String.valueOf(userId),
                        ObjectUtil.isNotEmpty(restrict.getRestrictRequest())?restrict.getRestrictRequest():rateLimit.restrictRequest(),
                        ObjectUtil.isNotEmpty(restrict.getWindowSecond())?restrict.getWindowSecond():rateLimit.windowSecond(),
                        ObjectUtil.isNotEmpty(restrict.getTimeUnit())?restrict.getTimeUnit():rateLimit.timeUnit());
            } catch (RedisConnectionFailureException | RedisSystemException e) {
                // Redis 不可用时降级放行，避免限流故障拖垮正常请求
                log.warn("限流检查失败，降级放行: userId={}, err={}", userId, e.getMessage());
            }
        }
    }
        return proceedingJoinPoint.proceed();
}



    /** 从 SecurityContext 取当前登录用户 userId） */
    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        return (Long) principal;
    }

}
