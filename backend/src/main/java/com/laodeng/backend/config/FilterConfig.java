package com.laodeng.backend.config;

import com.laodeng.backend.config.properties.AuthWhitelistProperties;
import com.laodeng.backend.config.properties.TokenProperties;
import com.laodeng.backend.exception.security.JwtAuthenticationEntryPoint;
import com.laodeng.backend.filter.JwtAuthenticationFilter;
import com.laodeng.backend.handler.RedisSecurityHandle;
import com.laodeng.backend.service.UserService;
import com.laodeng.backend.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/9/22 21:53
 * @description 过滤器配置类
 */
@Configuration
public class FilterConfig {
    /** JWT 工具类 */
    private final JwtUtils jwtUtils;
    /** Redis 安全操作处理器 */
    private final RedisSecurityHandle redisSecurityHandle;
    /** 免认证白名单路径 */
    private final List<String> authWhitelist;
    /** Token 请求头名称配置 */
    private final TokenProperties tokenProperties;
    /** 认证失败统一处理器 */
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    @Autowired
    public FilterConfig(JwtUtils jwtUtils,
                        RedisSecurityHandle redisSecurityHandle,
                        TokenProperties tokenProperties,
                        AuthWhitelistProperties authWhitelistProperties,
                        JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint) {
        this.jwtUtils = jwtUtils;
        this.redisSecurityHandle = redisSecurityHandle;
        this.authWhitelist = authWhitelistProperties.getWhitelist();
        this.tokenProperties = tokenProperties;
        this.jwtAuthenticationEntryPoint=jwtAuthenticationEntryPoint;
    }

    /**
     * JwtAuthenticationFilter 创建bean
     * @return JwtAuthenticationFilter的bean对象
     */
    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(){

        return new JwtAuthenticationFilter(
                this.jwtUtils,
                this.redisSecurityHandle,
                this.authWhitelist,
                this.tokenProperties,
                this.jwtAuthenticationEntryPoint);
    }

    /**
     * 将当前创建的bean排除在springboot的bean注册范围之内
     * @param jwtAuthenticationFilter JWT 认证过滤器实例
     * @return 已禁用自动注册的过滤器注册对象
     */
    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtAuthenticationFilterRegistration(JwtAuthenticationFilter jwtAuthenticationFilter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(jwtAuthenticationFilter);
        registration.setEnabled(false); // 关闭 Servlet 容器级自动注册，只保留 Security 链内的注册
        return registration;
    }

}
