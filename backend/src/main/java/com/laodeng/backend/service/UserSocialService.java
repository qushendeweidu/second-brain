package com.laodeng.backend.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.laodeng.backend.controller.github.GitHubBindingController;
import com.laodeng.backend.domain.po.UserRestrict;
import com.laodeng.backend.domain.po.UserSocial;
import com.laodeng.backend.handler.GitHubLoginHandle;
import com.laodeng.backend.service.impl.UserSocialServiceImpl;
import jakarta.servlet.http.HttpServletRequest;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/10/22 20:14
 * @description 用户身份绑定业务层
 */


public interface UserSocialService extends IService<UserSocial> {

    /**
     * 将当前登录用户绑定 GitHub 账户
     *
     * @param req GitHub 回调参数，包含授权码与 state
     */
    void bindWithGitHub(UserSocialServiceImpl.GithubCallbackReq req);

    /**
     * 解除当前登录用户的 GitHub 绑定
     */
    void unbind();

}
