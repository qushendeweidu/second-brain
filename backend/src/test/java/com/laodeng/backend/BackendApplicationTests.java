package com.laodeng.backend;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.crypto.SecretKey;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/7/28 15:06
 * @description 测试类
 */

@SpringBootTest
class BackendApplicationTests {

    /** 验证 Spring 上下文可启动，并打印随机生成的 HS512 密钥 */
    @Test
    void contextLoads() {
        SecretKey key = Jwts.SIG.HS512.key().build();
        System.out.println(Encoders.BASE64.encode(key.getEncoded()));
    }

}
