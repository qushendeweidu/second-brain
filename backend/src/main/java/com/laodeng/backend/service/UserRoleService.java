package com.laodeng.backend.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.laodeng.backend.domain.dto.UserRoleUpdateDTO;
import com.laodeng.backend.domain.po.UserRole;
import com.laodeng.backend.domain.vo.UserRoleVO;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/7/29 17:00
 * @description 用户权限业务层接口
 */

public interface UserRoleService extends IService<UserRole> {

    /**
     * 按用户 id 查询角色权限
     *
     * @param userId 用户 id
     * @return 角色权限视图对象
     */
    UserRoleVO getUserRoleByUserId(Long userId);

    /**
     * 更新用户角色权限，并清理登录状态促使用户重新登录刷新权限
     *
     * @param userRoleUpdateDTO 角色权限更新参数
     * @return 是否更新成功
     */
    boolean updateUserRole(UserRoleUpdateDTO userRoleUpdateDTO);

    /**
     * 删除用户角色权限，并清理登录状态
     *
     * @param userId 用户 id
     */
    void deleteUserRole(Long userId);
}
