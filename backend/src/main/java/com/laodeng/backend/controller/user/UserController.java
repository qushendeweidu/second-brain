package com.laodeng.backend.controller.user;

import cn.hutool.core.util.ObjectUtil;
import com.laodeng.backend.annotation.RateLimit;
import com.laodeng.backend.common.ErrorCode;
import com.laodeng.backend.common.PageResult;
import com.laodeng.backend.common.R;
import com.laodeng.backend.domain.dto.*;
import com.laodeng.backend.domain.vo.UserProfileVO;
import com.laodeng.backend.domain.vo.UserRestrictVO;
import com.laodeng.backend.domain.vo.UserRoleVO;
import com.laodeng.backend.domain.vo.UserVO;
import com.laodeng.backend.exception.ThrowUtils;
import com.laodeng.backend.service.UserProfileService;
import com.laodeng.backend.service.UserRestrictService;
import com.laodeng.backend.service.UserRoleService;
import com.laodeng.backend.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/7/26 19:06
 * @description user 相关的接口
 */
@Log4j2
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
@Validated
public class UserController {

    /** 用户业务服务 */
    private final UserService userService;
    /** 用户 Token 限流配置服务 */
    private final UserRestrictService userRestrictService;
    /** 用户角色权限服务 */
    private final UserRoleService userRoleService;
    /** 用户资料服务 */
    private final UserProfileService userProfileService;

    // ==================== 登陆注册部分 ====================
    /**
     * 登陆接口
     *
     * @param loginDTO 登录请求参数（用户名与密码）
     * @param request 当前 HTTP 请求，用于读取请求头中的长短 Token
     * @return 登录成功后返回的长短 Token
     */
    @PostMapping("/login")
    public R<Map<String, String>> login(@RequestBody @Valid LoginDTO loginDTO, HttpServletRequest request) {
        Map<String, String> isLogin = this.userService.login(loginDTO, request);
        return R.success(isLogin);
    }

    /**
     * 注册接口
     *
     * @param registerDTO 注册请求参数（用户名、密码等）
     * @return 注册成功的统一响应结果
     */
    @PostMapping("/register")
    public R<Void> register(@RequestBody @Valid RegisterDTO registerDTO) {
        this.userService.register(registerDTO);
        return R.success();
    }

    /**
     * 使用携带的长时token请求获得短时token
     *
     * @param request 当前 HTTP 请求，携带长时 Token
     * @return 新生成的短时 Token
     */
    @PostMapping("/get_short_token")
    public R<String> getShortToken(HttpServletRequest request) {
        return R.success(this.userService.getAccessToken(request));
    }

    // ==================== 用户部分 ====================
    /**
     * 管理员创建用户
     *
     * @param userCreateDTO 管理员创建用户时的用户信息
     * @return 新建用户的 id
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/create")
    public R<String> createUser(@Valid @RequestBody UserCreateDTO userCreateDTO) {
        return R.success(String.valueOf(this.userService.createUser(userCreateDTO)));
    }

    /**
     * 删除用户
     *
     * @param id 用户 id
     * @return 删除成功的统一响应结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public R<Void> deleteUser(@PathVariable Long id) {
        this.userService.deleteUser(id);
        return R.success();
    }

    /**
     * 更新用户
     *
     * @param userUpdateDTO 用户更新参数
     * @return 是否更新成功
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/update")
    public R<Boolean> updateUser(@Valid @RequestBody UserUpdateDTO userUpdateDTO) {
        return R.success(this.userService.updateUser(userUpdateDTO));
    }

    /**
     * 查询用户数据
     *
     * @param userDTO 用户查询条件（含分页参数）
     * @return 分页后的用户视图列表
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/list")
    @RateLimit
    public R<PageResult<UserVO>> getUserVOByUserDTO(@RequestBody @Valid UserDTO userDTO) {
        PageResult<UserVO> userVOByUserDTO = this.userService.getUserVOByUserDTO(userDTO);
        return R.success(userVOByUserDTO);
    }

    /**
     * 根据id查询
     *
     * @param id 用户 id
     * @return 用户视图信息
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}")
    public R<UserVO> getUserById(@PathVariable Long id) {
        return R.success(this.userService.getUserVOById(id));
    }
    // ==================== 用户权限部分 ====================

    /**
     * 删除用户权限
     *
     * @param userId 用户 id
     * @return 删除成功的统一响应结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/role/{userId}")
    public R<Void> deleteUserRole(@PathVariable Long userId) {
        this.userRoleService.deleteUserRole(userId);
        return R.success();
    }

    /**
     * 更新用户权限
     *
     * @param userRoleUpdateDTO 用户角色更新参数
     * @return 是否更新成功
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/role")
    public R<Boolean> updateUserRole(@Valid @RequestBody UserRoleUpdateDTO userRoleUpdateDTO) {
        return R.success(this.userRoleService.updateUserRole(userRoleUpdateDTO));
    }

    /**
     * 获取权限
     *
     * @param userId 用户 id
     * @return 用户的角色权限信息
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/role/{userId}")
    public R<UserRoleVO> getUserRole(@PathVariable Long userId) {
        return R.success(this.userRoleService.getUserRoleByUserId(userId));
    }

    // ==================== 用户配置文件部分 ====================
    /**
     * 删除用户配置文件类
     *
     * @param userId 用户 id
     * @param request 当前 HTTP 请求，用于校验操作者身份
     * @return 删除成功的统一响应结果
     */
    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/profile/{userId}")
    public R<Void> deleteUserProfile(@PathVariable Long userId, HttpServletRequest request) {
        this.userProfileService.deleteUserProfile(userId, request);
        return R.success();
    }

    /**
     * 保存用户头像
     *
     * @param multipartFile 上传的头像文件
     * @param request 当前 HTTP 请求，用于校验操作者身份
     * @param userId 用户 id
     * @return 上传后的头像访问地址
     */
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/saveUserAvatar")
    public R<String> saveUserAvatar(MultipartFile multipartFile, HttpServletRequest request, Long userId) {
        String avatarUrl = this.userProfileService.saveUserAvatar(multipartFile, userId, request);
        ThrowUtils.throwIf(ObjectUtil.isEmpty(avatarUrl), ErrorCode.UPLOAD_ERROR, "上传头像失败");
        return R.success(avatarUrl);
    }

    /**
     * 更新用户配置文件
     *
     * @param userProfileUpdateDTO 用户资料更新参数
     * @param request 当前 HTTP 请求，用于获取当前登录用户
     * @return 是否更新成功
     */
    @PreAuthorize("hasRole('USER')")
    @PatchMapping("/updateUserProfile")
    public R<Boolean> updateUserProfile(@RequestBody @Valid UserProfileUpdateDTO userProfileUpdateDTO, HttpServletRequest request) {
        boolean result = this.userProfileService.updateUserProfile(userProfileUpdateDTO, request);
        return R.success(result);
    }

    /**
     * 获取自身的用户配置文件
     *
     * @return 当前登录用户的资料信息
     */
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/profile/myself")
    public R<UserProfileVO> getUserProfileBySelf() {
        return R.success(this.userProfileService.getUserProfileBySelf());
    }

    /**
     * 根据用户id查询配置文件
     *
     * @param userId 用户 id
     * @return 指定用户的资料信息
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/profile/{userId}")
    public R<UserProfileVO> getUserProfileByUserId(@PathVariable Long userId) {
        return R.success(this.userProfileService.getUserProfileByUserId(userId));
    }

    /**
     * 根据用户 id 查询昵称（商品卖家展示用）
     *
     * @param userId 用户 id
     * @return 用户昵称，未设置时返回空字符串
     */
    @GetMapping("/profile/nickname/{userId}")
    public R<String> getNickNameByUserId(@PathVariable Long userId) {
        return R.success(this.userProfileService.getNickNameByUserId(userId));
    }

    // ==================== 用户收货地址部分 ====================
    /**
     * 查询指定用户的收货地址列表
     *
     * @param userId  用户 id
     * @param request 当前 HTTP 请求，用于校验操作者身份
     * @return 收货地址列表
     */
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/profile/address/{userId}")
    public R<List<String>> getAddressesByUserId(@PathVariable Long userId, HttpServletRequest request) {
        return R.success(this.userProfileService.getAddressesByUserId(userId, request));
    }

    /**
     * 新增收货地址
     *
     * @param userAddressDTO 用户 id 与地址
     * @param request        当前 HTTP 请求，用于校验操作者身份
     * @return 是否新增成功
     */
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/profile/address")
    public R<Boolean> addAddress(@RequestBody @Valid UserAddressDTO userAddressDTO, HttpServletRequest request) {
        return R.success(this.userProfileService.addAddress(userAddressDTO, request));
    }

    /**
     * 修改收货地址
     *
     * @param userAddressUpdateDTO 用户 id、原地址与新地址
     * @param request              当前 HTTP 请求，用于校验操作者身份
     * @return 是否修改成功
     */
    @PreAuthorize("hasRole('USER')")
    @PutMapping("/profile/address")
    public R<Boolean> updateAddress(@RequestBody @Valid UserAddressUpdateDTO userAddressUpdateDTO,
                                    HttpServletRequest request) {
        return R.success(this.userProfileService.updateAddress(userAddressUpdateDTO, request));
    }

    /**
     * 删除收货地址
     *
     * @param userAddressDTO 用户 id 与地址
     * @param request        当前 HTTP 请求，用于校验操作者身份
     * @return 是否删除成功
     */
    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/profile/address")
    public R<Boolean> deleteAddress(@RequestBody @Valid UserAddressDTO userAddressDTO, HttpServletRequest request) {
        return R.success(this.userProfileService.deleteAddress(userAddressDTO, request));
    }

    // ==================== 账户封禁部分 ====================
    /**
     * 封禁帐户
     *
     * @param blockedUserDTO 封禁账户的请求参数
     * @return 封禁成功的统一响应结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/blockedUser")
    public R<Void> blockedUser(@RequestBody @Valid BlockedUserDTO blockedUserDTO) {
        this.userService.blockedUser(blockedUserDTO);
        return R.success();
    }

    /**
     * 删除redis中的权限数据
     *
     * @param userId 用户 id
     * @return 删除成功的统一响应结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/deleteUserSecurity/{userId}")
    public R<Void> deleteUserSecurity(@PathVariable Long userId) {
        this.userService.deleteUserSecurity(userId);
        return R.success();
    }

    /**
     * 给用户的一段长时Token做限流
     *
     * @param restrictDTO 用户 Token 限流配置参数
     * @return 设置成功的统一响应结果
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/restrictUserToken")
    public R<Void> restrictUserToken(@RequestBody @Valid UserRestrictDTO restrictDTO) {
        this.userRestrictService.restrictUserToken(restrictDTO);
        return R.success();
    }

    /**
     * 查询用户限流配置
     *
     * @param userId 用户id
     * @return 限流配置
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/restrictUserToken/{userId}")
    public R<UserRestrictVO> getUserRestrict(@PathVariable Long userId) {
        return R.success(this.userRestrictService.getUserRestrict(userId));
    }

}
