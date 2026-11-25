package com.laodeng.backend.handler;

import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.laodeng.backend.common.ErrorCode;
import com.laodeng.backend.config.properties.GitHubOAuthAppProperties;
import com.laodeng.backend.config.properties.TokenProperties;
import com.laodeng.backend.exception.BusinessException;
import com.laodeng.backend.exception.ThrowUtils;
import com.laodeng.backend.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/10/10 23:27
 * @description GitHub登录封装操作
 */

@Log4j2
@Component
public class GitHubLoginHandle {
    /** 访问 GitHub 接口的 HTTP 客户端 */
    private final RestClient gitHubClient;
    /** GitHub OAuth 应用配置 */
    private final GitHubOAuthAppProperties gitHubOAuthAppProperties;
    /** GitHub 授权页面地址 */
    private final String AUTHOTIZEURL;
    /** GitHub 换取访问令牌的地址 */
    private final String TOKEN_URL;
    /** GitHub 获取用户信息的地址 */
    private final String USER_URL;
    /** 生成随机密钥的安全随机数生成器 */
    private final SecureRandom RANDOM;
    /** state 在 redis 中的键前缀 */
    private final String PREFIX;
    /** PKCE verifier 在 redis 中的键前缀 */
    private final String VERPREFIX;
    /** Redis 安全令牌处理器 */
    private final RedisSecurityHandle redisSecurityHandle;
    /** 随机密钥的字节长度 */
    private final int generateStateLength;
    /** Token 配置属性 */
    private final TokenProperties tokenProperties;
    /** JWT 工具类 */
    private final JwtUtils jwtUtils;

    @Autowired
    public GitHubLoginHandle(GitHubOAuthAppProperties gitHubOAuthAppProperties,
                             @Qualifier("githubRestClient") RestClient restClient,
                             RedisSecurityHandle redisSecurityHandle,
                             TokenProperties tokenProperties,
                             JwtUtils jwtUtils
    ) {
        this.gitHubOAuthAppProperties = gitHubOAuthAppProperties;
        this.redisSecurityHandle = redisSecurityHandle;
        this.gitHubClient = restClient;
        this.RANDOM = new SecureRandom();
        this.PREFIX = "oauth:state:";
        this.VERPREFIX = "oauth:verifier:";
        this.AUTHOTIZEURL= "https://github.com/login/oauth/authorize";
        this.TOKEN_URL = "https://github.com/login/oauth/access_token";
        this.USER_URL = "https://api.github.com/user";
        this.generateStateLength = 32;
        this.tokenProperties = tokenProperties;
        this.jwtUtils = jwtUtils;
    }


    /**
     * GitHub 换取访问令牌的响应体
     *
     * @param accessToken GitHub 返回的访问令牌
     * @param tokenType 令牌类型
     * @param scope 授权范围
     * @param error 错误标识，成功时为空
     * @param errorDescription 错误描述，成功时为空
     */
    @JsonIgnoreProperties(ignoreUnknown = true)   // GitHub 多返回字段也不报错
    public record GithubTokenResponse(
            @JsonProperty("access_token") String accessToken,   // GitHub 用下划线，Java 用驼峰，靠注解映射
            @JsonProperty("token_type") String tokenType,
            String scope,
            String error,
            @JsonProperty("error_description") String errorDescription) {}

    /**
     * GitHub 用户信息
     *
     * @param id GitHub 用户 id
     * @param login GitHub 登录名
     * @param name GitHub 昵称
     * @param avatarUrl GitHub 头像地址
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GithubUser(
            Long id,
            String login,
            String name,
            @JsonProperty("avatar_url") String avatarUrl) {}

    /**
     * 生成 GitHub 授权页面的跳转地址
     *
     * @return 携带 state 与 PKCE code_challenge 的授权地址
     */
    public String githubLogin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long userId = (Long)authentication.getPrincipal();
        ThrowUtils.throwIf(ObjectUtil.isEmpty(userId),ErrorCode.NOT_LOGIN_ERROR);
        // state密钥创建存入redis并返回
        String generateState = generateSecret(this.PREFIX+userId,userId);
        // verifier密钥创建并存入redis并返回
        String generateVerifier = generateSecret(this.VERPREFIX+userId,userId);
        return UriComponentsBuilder.fromUriString(this.AUTHOTIZEURL)
                .queryParam("client_id", this.gitHubOAuthAppProperties.getClientId())
                .queryParam("redirect_uri", this.gitHubOAuthAppProperties.getRedirectUri())
                .queryParam("state", generateState) // 一次性防伪密钥
                .queryParam("code_challenge",s256(generateVerifier))
                .queryParam("code_challenge_method", "S256")
                .build()
                .encode()      // 这一步做 URL 编码
                .toUriString();
    }

    /**
     * 校验回调参数并获取 GitHub 用户信息
     *
     * @param userId 当前登录用户 id
     * @param code GitHub 返回的授权码
     * @param state GitHub 回传的防伪 state
     * @return GitHub 用户信息
     */
    public GithubUser githubCallback(Long userId, String code, String state) {
        String verifier = validate(userId, state);
        String accessToken = exchangeToken(code, verifier);
        return fetchUser(accessToken);
    }

    // 一次性消费用完即删校验
    /**
     * 校验 state 并取回 PKCE verifier
     *
     * @param userId 当前登录用户 id
     * @param state GitHub 回传的防伪 state
     * @return redis 中保存的 PKCE verifier
     */
    public String validate(Long userId,String state) {
        if (ObjectUtil.isEmpty(userId)|| ObjectUtil.isEmpty(state)) {
            throw new BusinessException(ErrorCode.PARAMS_EMPTY_ERROR);
        }
        // 两个 key 都"读取并删除"
        String savedState = this.redisSecurityHandle.deleteAndGetSecurityKey(this.PREFIX + userId);
        String verifier = this.redisSecurityHandle.deleteAndGetSecurityKey(this.VERPREFIX + userId);
        ThrowUtils.throwIf(savedState == null || verifier == null ||
                        !MessageDigest.isEqual(state.getBytes(StandardCharsets.UTF_8),savedState.getBytes(StandardCharsets.UTF_8)),
                ErrorCode.VERIFIER_ERROR); // 过期、伪造、CSRF 都将异常在这里抛出
        return verifier;
    }

    /**
     * 使用授权码和 PKCE verifier 换取 GitHub 访问令牌
     *
     * @param code GitHub 返回的授权码
     * @param verifier PKCE 校验码
     * @return GitHub 访问令牌
     */
    public String exchangeToken(String code,String verifier){
        //创建一个Map之后给URL的参数放进post请求的请求body中
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", this.gitHubOAuthAppProperties.getClientId());
        form.add("client_secret", this.gitHubOAuthAppProperties.getClientSecret());
        form.add("code", code);
        form.add("redirect_uri", this.gitHubOAuthAppProperties.getRedirectUri());
        form.add("code_verifier", verifier);   // 钥匙在这里第一次出场

        GithubTokenResponse res;

        try {
            res = this.gitHubClient.post()
                    .uri(TOKEN_URL)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)   // 不加会返回表单字符串，解析失败
                    .body(form)
                    .retrieve()//从这里开始获得响应
                    .body(GithubTokenResponse.class);
        }catch (RestClientException e) {
            log.error("请求 GitHub 失败，检查网络和代理", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }

        // code 错误或过期时 GitHub 仍返回 200，错误写在响应体里，不能只看状态码
        if (res == null || res.accessToken() == null) {
            //如果当前响应为空或者响应中的通关token为空
            log.warn("GitHub 换 token 失败: {}", res == null ? "无响应" : res.errorDescription());
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }
        return res.accessToken();

    }


    /**
     * 根据访问令牌获取 GitHub 用户信息
     *
     * @param accessToken GitHub 访问令牌
     * @return GitHub 用户信息
     */
    private GithubUser fetchUser(String accessToken) {
        GithubUser user;
        try {
            user = this.gitHubClient.get()
                    .uri(this.USER_URL)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .header(HttpHeaders.ACCEPT, "application/vnd.github+json")
                    .retrieve()//从这里开始获得响应
                    .body(GithubUser.class);
        } catch (RestClientException e) {
            log.error("获取 GitHub 用户信息失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }
        if (user == null || user.id() == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }
        return user;
    }

    /**
     * 生成并保存加密密钥，5 分钟过期
     *
     * @param key redis 中的存储键
     * @param userId 当前登录用户 id
     * @return 生成的随机密钥
     */
    public String generateSecret(String key , Long userId) {
        byte[] bytes = new byte[this.generateStateLength];
        this.RANDOM.nextBytes(bytes);
        //.withoutPadding()：去除填充字符（=）
        //Base64.getUrlEncoder()：URL 安全编码器
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        // 将当前用户的防伪字段存储进redis
        this.redisSecurityHandle.createOrUpdateSecurityKey(key, secret,5,TimeUnit.MINUTES);
        return secret;
    }

    /**
     * 计算 PKCE 的 S256 代码挑战
     *
     * @param verifier PKCE 校验码
     * @return Base64 URL 编码的 SHA-256 摘要
     */
    private String s256(String verifier) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR);
        }
    }



}
