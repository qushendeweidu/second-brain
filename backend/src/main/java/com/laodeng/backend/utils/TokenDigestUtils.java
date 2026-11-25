package com.laodeng.backend.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/11/6 21:36
 * @description token加工工具类
 */
public class TokenDigestUtils {


    private TokenDigestUtils() {
    }

    /**
     * 计算 Token 的 SHA-256 摘要，输出小写十六进制字符串
     *
     * @param token 待摘要的 Token 原文，按 UTF-8 编码参与计算
     * @return 64 位十六进制摘要字符串
     * @throws IllegalStateException 当前 JVM 不支持 SHA-256 算法时抛出
     */
    public static String sha256(String token) {
        try {
            // 从工厂方法中创建实例
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            // 根据UTF-8的字符集转化成字符数组
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            // 将二进制的字符数组转化成十六进制字符
            return HexFormat.of().formatHex(hash);
            //若是当前实例不存在则捕获异常
        } catch (NoSuchAlgorithmException e) {
            // 因为当前的这个实例是
            throw new IllegalStateException(e);
        }
    }
}
