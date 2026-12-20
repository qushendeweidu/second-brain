package com.laodeng.backend.annotation;

import java.lang.annotation.*;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/12/18 10:00
 * @description 热数据缓存清除注解
 * 注解在方法上生效
 * 标注在写操作方法上，方法成功返回后清除对应的热数据缓存
 */

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface HotDataEvict {

    String prefix();
    String key();

}
