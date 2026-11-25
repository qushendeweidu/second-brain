package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 用户角色与权限更新请求。
 *
 * @author laodeng
 * @description 用户角色与权限更新请求DTO类
 */
@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserRoleUpdateDTO {

    /** 用户 id，不能为空 */
    @NotNull(message = "用户id不能为空")
    private Long userId;

    /** 角色列表，单个角色不能为空且长度不超过 50，为空时不更新 */
    private List<@NotBlank(message = "角色不能为空")
            @Size(max = 50, message = "单个角色长度不能超过 50") String> roles;

    /** 权限列表，单个权限不能为空且长度不超过 100，为空时不更新 */
    private List<@NotBlank(message = "权限不能为空")
            @Size(max = 100, message = "单个权限长度不能超过 100") String> permissions;
}
