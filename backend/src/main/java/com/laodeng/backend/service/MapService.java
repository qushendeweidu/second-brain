package com.laodeng.backend.service;

import java.math.BigDecimal;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/11/20 08:33
 * @description 地图服务业务层接口
 */
public interface MapService {

    /**
     * 直接根据经纬度调用高德的逆地理编码获取地址名之后
     *
     * @param longitude 经度
     * @param latitude  纬度
     */
    String getAddress(BigDecimal longitude, BigDecimal latitude);

}
