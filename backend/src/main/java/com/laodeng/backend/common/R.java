package com.laodeng.backend.common;

import cn.hutool.http.HttpStatus;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/2/18 11:18
 * @description 相应通用类
 */
@Data
@NoArgsConstructor
public class R<T> implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /** 响应状态码，默认取成功码 */
    private Integer code = NORMAL_CODE;

    /** 响应提示信息，默认空串 */
    private String msg = "";

    /** 业务返回数据 */
    private T data;

    /** 成功提示语 */
    public static final String SUCCESS = "成功";

    /** 失败提示语 */
    public static final String FAILURE = "失败";

    /** 错误响应状态码，取 HTTP 500 */
    public static final Integer ERROR_CODE = HttpStatus.HTTP_INTERNAL_ERROR;

    /** 正常响应状态码，取 HTTP 200 */
    public static final Integer NORMAL_CODE = HttpStatus.HTTP_OK;

    // 给正确响应做数据封装的构造方法
    public R(Integer code, T data, String msg) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    // 用来给错误响应做消息封装的构造方法
    public R(Integer code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    /**
     * 构造无数据的成功响应
     *
     * @return 仅携带成功状态码与提示语的响应
     */
    public static<T> R<T> success(){
        return new R<>(NORMAL_CODE, SUCCESS);
    }

    /**
     * 构造携带数据的成功响应
     *
     * @param data 业务返回数据
     * @return 携带数据的成功响应
     */
    public static<T> R<T> success(T data){
        return new R<>(NORMAL_CODE, data, SUCCESS);
    }

    /**
     * 根据错误码枚举构造错误响应
     *
     * @param errorCode 错误码枚举，提供状态码与默认提示语
     * @return 使用枚举状态码与提示语的错误响应
     */
    public static<T> R<T> error(ErrorCode errorCode){
        return new R<>(errorCode.getCode(), errorCode.getMessage());
    }

    /**
     * 根据错误码枚举构造错误响应，并覆盖提示语
     *
     * @param errorCode 错误码枚举，提供状态码
     * @param msg       自定义错误提示语
     * @return 使用枚举状态码与自定义提示语的错误响应
     */
    public static<T> R<T> error(ErrorCode errorCode, String msg){
        return new R<>(errorCode.getCode(), msg);
    }

    /**
     * 构造默认错误响应
     *
     * @return 状态码为 500、提示语为失败的默认错误响应
     */
    public static<T> R<T> error(){
        return new R<>(ERROR_CODE, FAILURE);
    }

}
