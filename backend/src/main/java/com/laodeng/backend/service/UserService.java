package com.laodeng.backend.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.laodeng.backend.common.PageResult;
import com.laodeng.backend.domain.dto.*;
import com.laodeng.backend.domain.po.User;
import com.laodeng.backend.domain.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/7/26 09:16
 * @description 用户业务层接口
 */

public interface UserService extends IService<User> {

    /**
     * 分页查询用户视图对象列表
     *
     * @param userDTO 用户查询条件与分页参数
     * @return 用户分页结果
     */
    PageResult<UserVO> getUserVOByUserDTO(UserDTO userDTO);

    /**
     * 按 id 查询用户视图对象，包含角色与资料信息
     *
     * @param id 用户 id
     * @return 用户视图对象
     */
    UserVO getUserVOById(Long id);

    /**
     * 创建用户，同时写入默认角色与初始资料
     *
     * @param userCreateDTO 用户创建参数
     * @return 新用户 id
     */
    Long createUser(UserCreateDTO userCreateDTO);

    /**
     * 更新用户账号及其资料信息
     *
     * @param userUpdateDTO 用户更新参数
     * @return 是否更新成功
     */
    boolean updateUser(UserUpdateDTO userUpdateDTO);

    /**
     * 删除用户及其角色、资料并清理登录状态
     *
     * @param id 用户 id
     */
    void deleteUser(Long id);

    /**
     * 用户登录并签发长时 token 与短时 token
     *
     * @param loginDTO 登录凭证，包含账号与密码
     * @param request  当前 HTTP 请求，用于读取已携带的 token
     * @return 需要下发的 token 映射，键为 token 名称
     */
    Map<String, String> login(LoginDTO loginDTO, HttpServletRequest request);

    /**
     * 注册账户，使用默认角色与资料创建用户
     *
     * @param registerDTO 注册参数，包含账号与密码
     */
    void register(RegisterDTO registerDTO);

    /**
     * 封禁用户，支持设置限时封禁时长
     *
     * @param userId 封禁参数，包含用户 id、封禁状态与封禁时长
     */
    void blockedUser(BlockedUserDTO userId);

    /**
     * 删除用户的登录安全状态，使其长时 token 失效
     *
     * @param userId 用户 id
     */
    void deleteUserSecurity(Long userId);

    /**
     * 使用长时 token 换取新的短时 token
     *
     * @param request 当前 HTTP 请求，从中读取长时 token
     * @return 新的短时 token
     */
    String getAccessToken(HttpServletRequest request);
}
