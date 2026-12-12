package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/11/29
 * @description 用户收货地址修改 DTO 类
 */
@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserAddressUpdateDTO {

    /** 用户 id */
    @NotNull(message = "用户 id 不能为空")
    private Long userId;

    /** 修改前的地址 */
    @NotBlank(message = "原地址不能为空")
    @Size(max = 255, message = "原地址长度不能超过 255")
    private String oldAddress;

    /** 修改后的地址 */
    @NotBlank(message = "新地址不能为空")
    @Size(max = 255, message = "新地址长度不能超过 255")
    private String newAddress;

}
