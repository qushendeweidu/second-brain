package com.laodeng.backend.aspect;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.laodeng.backend.annotation.HotDataDefend;
import com.laodeng.backend.common.ErrorCode;
import com.laodeng.backend.exception.ThrowUtils;
import com.laodeng.backend.handler.RedisDataHandle;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/12/16 12:03
 * @description 热数据请求防护切面类
 */


@Aspect
@Component
@RequiredArgsConstructor
public class HotDataDefendAspect {
    private final RedisDataHandle redisDataHandle;

    private static final String NULL_HOLDER = "__HOT_DATA_NULL__";

    /**
     * 热数据防护环绕方法
     * @param proceedingJoinPoint 目标方法执行点
     */
    @Around("@annotation(hotDataDefend)")
    public Object hotDataDefend(ProceedingJoinPoint proceedingJoinPoint, HotDataDefend hotDataDefend) throws Throwable {
        //实现根据注解配置的参数key值，去匹配标注过注解的方法的参数名，获取真正的key值。
        String key = hotDataDefend.prefix()+":"+getKeyFromArg(proceedingJoinPoint, hotDataDefend);//将key前缀加上冒号再结合上一般是从方法参数上动态获取的
        Object hotData = this.redisDataHandle.getHotData(key);
        if (ObjectUtil.isNotEmpty(hotData)) {
            return NULL_HOLDER.equals(hotData) ? null : hotData;
        }
        // 命中失败：放行目标方法，数据库查询就在目标方法体内执行
        // 主要目的是，作为哨兵，防御用户多次请求不存在的id创造出来的数据
        hotData = proceedingJoinPoint.proceed();
        if (ObjectUtil.isEmpty(hotData)) {
            //判断当前是否允许空值存在，不允许就直接抛出异常
            ThrowUtils.throwIf(!hotDataDefend.cacheNull(), ErrorCode.NOT_FOUND_ERROR);
            // 当前允许空值存在
            redisDataHandle.createOrUpdateHotData(
                    key, NULL_HOLDER, hotDataDefend.nullTtl(), TimeUnit.SECONDS);
            return hotData;
        }
        this.redisDataHandle.createOrUpdateHotData(key,hotData,hotDataDefend.ttl(),hotDataDefend.timeUnit());
        return hotData;
    }

    /**
     * 从参数中获取key
     * @param proceedingJoinPoint 过程切面接口
     * @param hotDataDefend 热数据防护注解
     * @return 获取注解参数的参数名的参数值
     */
    private String getKeyFromArg(ProceedingJoinPoint proceedingJoinPoint, HotDataDefend hotDataDefend){
        MethodSignature methodSignature = (MethodSignature) proceedingJoinPoint.getSignature();
        String[] argNames = methodSignature.getParameterNames(); //从方法签名中获取的参数名
        Object[] args = proceedingJoinPoint.getArgs(); //从过程切面接口中获取的参数值
        if (ObjectUtil.isEmpty(argNames)){
            return hotDataDefend.key();
        }
        String[] keyPath = hotDataDefend.key().split("\\.");
        for (int i = 0; i < argNames.length; i++) {
            if (ObjectUtil.notEqual(keyPath[0],argNames[i])){
                continue;
            }
            Object value = args[i];
            for (int j = 1; j < keyPath.length && ObjectUtil.isNotEmpty(value); j++) {
                value = BeanUtil.getProperty(value,keyPath[j]);
            }
            ThrowUtils.throwIf(ObjectUtil.isEmpty(value), ErrorCode.NOT_FOUND_ERROR);
            return String.valueOf(value);
        }
        return hotDataDefend.key();
    }
}
