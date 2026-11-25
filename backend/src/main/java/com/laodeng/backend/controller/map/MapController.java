package com.laodeng.backend.controller.map;

import com.laodeng.backend.common.R;
import com.laodeng.backend.service.MapService;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/11/19 22:47
 * @description 地图接口类
 */

@Validated
@RestController
@RequestMapping("/map")
@RequiredArgsConstructor
public class MapController {
    /** 地图业务服务 */
    private final MapService mapService;

    /**
     * 根据经纬度反查所在地（高德 regeo 接口代理）
     * @param longitude 经度，范围 -180~180，最多 6 位小数
     * @param latitude 纬度，范围 -90~90，最多 6 位小数
     * @return 高德接口返回的原始 JSON 字符串
     */
    @GetMapping("/getLocation")
    public R<String> getLocation(
            @RequestParam
            @DecimalMin(value = "-180.0", message = "经度不能小于 -180")
            @DecimalMax(value = "180.0", message = "经度不能大于 180")
            @Digits(integer = 3, fraction = 6, message = "经度最多 3 位整数、6 位小数")
            BigDecimal longitude,
            @RequestParam
            @DecimalMin(value = "-90.0", message = "纬度不能小于 -90")
            @DecimalMax(value = "90.0", message = "纬度不能大于 90")
            @Digits(integer = 2, fraction = 6, message = "纬度最多 2 位整数、6 位小数")
            BigDecimal latitude) {
        String Location = this.mapService.getLocation(longitude, latitude);
        return R.success(Location);
    }

}
