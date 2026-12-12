package com.laodeng.backend.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.laodeng.backend.domain.dto.UserAddressDTO;
import com.laodeng.backend.domain.dto.UserAddressUpdateDTO;
import com.laodeng.backend.domain.dto.UserProfileUpdateDTO;
import com.laodeng.backend.domain.po.UserProfile;
import com.laodeng.backend.domain.vo.UserProfileVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/8/6 12:36
 * @description 用户配置文件业务层接口
 */

public interface UserProfileService extends IService<UserProfile> {

    /**
     * 上传并保存用户头像
     *
     * @param multipartFile 头像文件
     * @param userId        用户 id
     * @param request       当前 HTTP 请求，用于校验操作人身份
     * @return 头像访问地址
     */
    String saveUserAvatar(MultipartFile multipartFile, Long userId, HttpServletRequest request);

    /**
     * 更新用户资料信息
     *
     * @param userProfileUpdateDTO 用户资料更新参数
     * @param request              当前 HTTP 请求，用于校验操作人身份
     * @return 是否更新成功
     */
    boolean updateUserProfile(UserProfileUpdateDTO userProfileUpdateDTO, HttpServletRequest request);

    /**
     * 按用户 id 查询用户资料
     *
     * @param userId 用户 id
     * @return 用户资料视图对象
     */
    UserProfileVO getUserProfileByUserId(Long userId);

    /**
     * 根据用户 id 查询昵称
     *
     * @param userId 用户 id
     * @return 用户昵称，未设置时返回空字符串
     */
    String getNickNameByUserId(Long userId);

    /**
     * 查询当前登录用户的资料
     *
     * @return 用户资料视图对象
     */
    UserProfileVO getUserProfileBySelf();

    /**
     * 删除指定用户的资料
     *
     * @param userId  用户 id
     * @param request 当前 HTTP 请求，用于校验操作人身份
     */
    void deleteUserProfile(Long userId, HttpServletRequest request);

    /**
     * 查询指定用户的收货地址列表
     *
     * @param userId  用户 id
     * @param request 当前 HTTP 请求，用于校验操作人身份
     * @return 地址列表，无地址时返回空列表
     */
    List<String> getAddressesByUserId(Long userId, HttpServletRequest request);

    /**
     * 新增收货地址
     *
     * @param userAddressDTO 用户 id 与地址
     * @param request        当前 HTTP 请求，用于校验操作人身份
     * @return 是否新增成功
     */
    boolean addAddress(UserAddressDTO userAddressDTO, HttpServletRequest request);

    /**
     * 修改收货地址
     *
     * @param userAddressUpdateDTO 用户 id、原地址与新地址
     * @param request              当前 HTTP 请求，用于校验操作人身份
     * @return 是否修改成功
     */
    boolean updateAddress(UserAddressUpdateDTO userAddressUpdateDTO, HttpServletRequest request);

    /**
     * 删除收货地址
     *
     * @param userAddressDTO 用户 id 与地址
     * @param request        当前 HTTP 请求，用于校验操作人身份
     * @return 是否删除成功
     */
    boolean deleteAddress(UserAddressDTO userAddressDTO, HttpServletRequest request);
}
