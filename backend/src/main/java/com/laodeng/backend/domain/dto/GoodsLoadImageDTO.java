package com.laodeng.backend.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/11/12 22:46
 * @description 商品照片上传DTO类
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class GoodsLoadImageDTO {

    /** 商品 id */
    private Long goodsId;

    /** 上传的商品图片文件，不能为空 */
    @NotNull(message = "商品图片不能为空")
    private MultipartFile file;

}
