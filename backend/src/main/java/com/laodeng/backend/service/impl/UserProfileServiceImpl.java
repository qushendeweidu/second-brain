package com.laodeng.backend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.laodeng.backend.common.ErrorCode;
import com.laodeng.backend.config.properties.TokenProperties;
import com.laodeng.backend.domain.dto.UserProfileUpdateDTO;
import com.laodeng.backend.domain.po.UserProfile;
import com.laodeng.backend.domain.vo.UserProfileVO;
import com.laodeng.backend.exception.ThrowUtils;
import com.laodeng.backend.mapper.UserProfileMapper;
import com.laodeng.backend.service.UserProfileService;
import com.laodeng.backend.utils.JwtUtils;
import com.laodeng.backend.utils.MinIOUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/8/6 12:37
 * @description 用户配置文件业务层实现类
 */
@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl extends ServiceImpl<UserProfileMapper, UserProfile> implements UserProfileService {
    /** MinIO 工具类，用于上传头像文件 */
    private final MinIOUtils minIOUtils;
    /** JWT 工具类，用于解析 token */
    private final JwtUtils jwtUtils;
    /** Token 配置属性，提供 token 相关的配置项 */
    private final TokenProperties tokenProperties;
    /** Ant 风格路径匹配器 */
    private final AntPathMatcher rolematcher = new AntPathMatcher();

    @Override
    public String saveUserAvatar(MultipartFile multipartFile, Long userId, HttpServletRequest request) {
        checkManagePermission(userId, request);
        UserProfile userProfile = getProfile(userId);
        String avatarUrl = this.minIOUtils.uploadFile(multipartFile);
        userProfile.setAvatar(avatarUrl);
        ThrowUtils.throwIf(!this.updateById(userProfile), ErrorCode.USER_UPDATE_ERROR);
        return avatarUrl;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateUserProfile(UserProfileUpdateDTO userProfileUpdateDTO, HttpServletRequest request) {
        ThrowUtils.throwIf(userProfileUpdateDTO.getUserId() == null, ErrorCode.PARAMS_ERROR);
        checkManagePermission(userProfileUpdateDTO.getUserId(), request);
        UserProfile userProfile = getProfile(userProfileUpdateDTO.getUserId());
        if (userProfileUpdateDTO.getNickName() != null) {
            userProfile.setNickName(userProfileUpdateDTO.getNickName());
        }
        if (userProfileUpdateDTO.getEmail() != null) {
            userProfile.setEmail(userProfileUpdateDTO.getEmail());
        }
        if (userProfileUpdateDTO.getPhone() != null) {
            userProfile.setPhone(userProfileUpdateDTO.getPhone());
        }
        if (userProfileUpdateDTO.getBio() != null) {
            userProfile.setBio(userProfileUpdateDTO.getBio());
        }
        if (userProfileUpdateDTO.getAvatar() != null) {
            userProfile.setAvatar(userProfileUpdateDTO.getAvatar());
        }
        ThrowUtils.throwIf(!this.updateById(userProfile), ErrorCode.USER_UPDATE_ERROR);
        return true;
    }


    @Override
    public UserProfileVO getUserProfileByUserId(Long userId) {
        ThrowUtils.throwIf(ObjectUtil.isEmpty(userId), ErrorCode.PARAMS_ERROR);
        return toVO(getProfile(userId));
    }

    @Override
    public UserProfileVO getUserProfileBySelf() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        ThrowUtils.throwIf(auth == null || !(auth.getPrincipal() instanceof Long), ErrorCode.NOT_LOGIN_ERROR);
        return toVO(getProfile((Long) auth.getPrincipal()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUserProfile(Long userId, HttpServletRequest request) {
        checkManagePermission(userId, request);
        boolean result = this.remove(new LambdaQueryWrapper<UserProfile>()
                .eq(UserProfile::getUserId, userId));
        ThrowUtils.throwIf(!result, ErrorCode.NOT_FOUND_ERROR);
    }

    /**
     * 获取用户配置文件类
     * @param userId 用户 id
     * @return 用户资料实体
     */
    private UserProfile getProfile(Long userId) {
        UserProfile userProfile = this.getOne(new LambdaQueryWrapper<UserProfile>()
                .eq(UserProfile::getUserId, userId));
        ThrowUtils.throwIf(userProfile == null, ErrorCode.NOT_FOUND_ERROR);
        return userProfile;
    }

    /**
     * 将用户配置文件转化成VO类
     * @param userProfile 用户资料实体
     * @return 用户资料视图对象
     */
    private UserProfileVO toVO(UserProfile userProfile) {
        UserProfileVO userProfileVO = new UserProfileVO();
        BeanUtil.copyProperties(userProfile, userProfileVO);
        return userProfileVO;
    }

    /**
     * 判断当前是本人或者是管理员
     * @param userId 目标用户 id
     * @param request 当前 HTTP 请求
     */
    private void checkManagePermission(Long userId, HttpServletRequest request) {
        ThrowUtils.throwIf(ObjectUtil.isEmpty(request), ErrorCode.PARAMS_ERROR); //参数请求对象为空则抛异常
        Authentication auth = SecurityContextHolder.getContext().getAuthentication(); // 获取security封装对象
        ThrowUtils.throwIf(auth == null || !auth.isAuthenticated(), ErrorCode.NOT_LOGIN_ERROR);//判断当前拿到的security对象是否存在
        Collection<? extends GrantedAuthority> authorities = auth.getAuthorities(); // 这里是只读场景使用extend
        ThrowUtils.throwIf(ObjectUtil.isEmpty(authorities), ErrorCode.NO_AUTH_ERROR); // 当前存储的security的用户ID为空则抛异常
        List<String> roles = authorities.stream()
                .map(GrantedAuthority::getAuthority).filter(Objects::nonNull)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .toList();
        Long currentUserId = (Long) auth.getPrincipal(); // 获取当前请求的security上下文的用户ID（这里的userId就是在拦截器处由携带的token存入的）
        // 判断当前用户的security上下文中是否包含ADMIN权限
        ThrowUtils.throwIf(!ObjectUtil.equal(userId, currentUserId) && !roles.contains("ADMIN"), ErrorCode.NO_AUTH_ERROR);
    }

}
