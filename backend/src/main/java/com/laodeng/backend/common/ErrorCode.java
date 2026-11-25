package com.laodeng.backend.common;

import lombok.Getter;

/**
 * 错误码规则：
 * 第1位 — 错误类别（4:客户端错误, 5:服务端错误）
 * 第2-3位 — 模块编号（00:通用, 01:认证, 02:用户, 03:文件）
 * 第4-5位 — 模块内序号
 *
 * @author laodeng
 * @description 业务错误码枚举，统一维护状态码与错误提示语
 */
@Getter
public enum ErrorCode {

    // ==================== 成功 ====================
    SUCCESS(200, "ok"),

    // ==================== 客户端错误 - 通用 (400xx) ====================
    PARAMS_ERROR(40001, "请求参数错误"),
    NOT_FOUND_ERROR(40002, "请求数据不存在"),
    FORBIDDEN_ERROR(40003, "禁止访问"),
    PARAMS_EMPTY_ERROR(40004, "请求参数为空"),

    // ==================== 客户端错误 - 认证模块 (401xx) ====================
    NOT_LOGIN_ERROR(40101, "未登录"),
    TOKEN_EXPIRED_ERROR(40102, "token已过期"),
    TOKEN_ERROR(401,"无效token"),
    NO_AUTH_ERROR(40103, "无权限"),
    NO_ROLE_ERROR(40104, "无角色权限"),
    TOKEN_CREATE_ERROR(40105,"Token创建失败"),
    // ==================== 客户端错误 - 用户模块 (402xx) ====================
    LOGIN_ERROR(40201, "登录失败"),
    REGISTER_ERROR(40202, "注册失败"),
    USER_NOT_FOUND_ERROR(40203, "用户不存在"),
    PASSWORD_ERROR(40204, "密码错误"),
    USER_UPDATE_ERROR(40205, "用户信息更新失败"),
    USER_CREATED_ERROR(40206,"用户创建失败"),
    USER_BLOCKED(40207,"账户已被封禁"),
    USER_RESTRICTED(40208,"用户已被限流"),
    USER_PROFILE_CREATED_ERROR(40209,"用户配置文件创建失败"),
    USER_ROLE_CREATED_ERROR(40210,"用户权限创建失败"),
    USER_NAME_REPEATED_ERROR(40211,"账户名重复"),
    // ==================== 客户端错误 - 文件模块 (403xx) ====================
    UPLOAD_ERROR(40301, "文件上传失败"),
    DOWNLOAD_ERROR(40302, "文件下载失败"),
    FILE_NOT_FOUND_ERROR(40303, "文件不存在"),
    ACHIEVE_FILE_URL_ERROR(40304,"文件路径获取异常"),

    // ==================== 服务端错误 - 系统级 (500xx) ====================
    SYSTEM_ERROR(50001, "系统内部异常"),
    OPERATION_ERROR(50002, "操作失败"),
    SERIALIZE_ERROR(50003, "序列化失败"),
    DESERIALIZE_ERROR(50004, "反序列化失败"),
    // ==================== 服务端错误 - 系统级 (500xx) ====================
    BUSINESS_ERROR(50005, "业务错误"),

    // ==================== redis错误 (600xx) ====================
    REDIS_ERROR(60001,"redis出现错误"),
    REDIS_CONNECTION_ERROR(60002,"redis连接失败"),


    // ==================== 校验错误 (700xx) ====================
    VERIFIER_ERROR(70001,"校验失败"),

    // ==================== redis错误 (800xx) ====================
    LOCATION_ERROR(80001,"地址获取失败");

    /** 错误码数值 */
    private final int code;

    /** 错误提示语 */
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

}