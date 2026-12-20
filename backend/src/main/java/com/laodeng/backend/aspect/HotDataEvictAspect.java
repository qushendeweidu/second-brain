package com.laodeng.backend.aspect;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.laodeng.backend.annotation.HotDataEvict;
import com.laodeng.backend.common.ErrorCode;
import com.laodeng.backend.exception.ThrowUtils;
import com.laodeng.backend.handler.RedisDataHandle;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/12/18 10:00
 * @description 热数据缓存清除切面类
 */


@Aspect
@Component
@RequiredArgsConstructor
public class HotDataEvictAspect {
    /** 热点数据 Redis 读写处理类 */
    private final RedisDataHandle redisDataHandle;

    /**
     * 目标方法成功返回后清除对应的热数据缓存
     *
     * @param joinPoint 目标方法执行点
     * @param hotDataEvict 热数据缓存清除注解
     */
    @AfterReturning("@annotation(hotDataEvict)")
    public void hotDataEvict(JoinPoint joinPoint, HotDataEvict hotDataEvict) {
        String key = hotDataEvict.prefix() + ":" + getKeyFromArg(joinPoint, hotDataEvict);
        this.redisDataHandle.deleteHotData(key);
    }

    /**
     * 根据注解配置的参数 key 值匹配目标方法参数名，获取真正的 key 值
     *
     * @param joinPoint 目标方法执行点
     * @param hotDataEvict 热数据缓存清除注解
     * @return 匹配到的参数值，未匹配到参数名时返回注解 key 本身
     */
    private String getKeyFromArg(JoinPoint joinPoint, HotDataEvict hotDataEvict) {
        MethodSignature methodSignature = (MethodSignature) joinPoint.getSignature();
        String[] argNames = methodSignature.getParameterNames();
        Object[] args = joinPoint.getArgs();
        if (ObjectUtil.isEmpty(argNames)){
            return hotDataEvict.key();
        }
        String[] keyPath = hotDataEvict.key().split("\\.");
        for (int i=0;i < argNames.length;i++){
            if (ObjectUtil.notEqual(argNames[i],keyPath[0])){
                continue;
            }
            Object value = args[i];
            //再去获取更深层的直到到达注解参数的key字符串的那一层为止
            for (int j = 1; j < keyPath.length && ObjectUtil.isNotEmpty(value); j++) {
                //层层剥洋葱，上一层的value作为对象获取下一层，因此不能省略
                value = BeanUtil.getProperty(value,keyPath[j]);
            }
            ThrowUtils.throwIf(ObjectUtil.isEmpty(value), ErrorCode.NOT_FOUND_ERROR);
            return String.valueOf(value);
        }
        return hotDataEvict.key();
    }
}
