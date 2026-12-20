package com.laodeng.backend.annotation;

import java.lang.annotation.*;
import java.util.concurrent.TimeUnit;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/12/16 11:28
 * @description 热数据防御注解
 * 注解在方法上生效
 * 注解在运行时
 */

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface HotDataDefend {

    String prefix();
    String key();
    long ttl() default 30;
    TimeUnit timeUnit() default TimeUnit.MINUTES;
    boolean cacheNull() default true; // 是否允许当前的
    long nullTtl() default 60;

}
