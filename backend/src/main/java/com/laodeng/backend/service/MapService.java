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
     * 根据经纬度获取地理位置描述
     *
     * @param longitude 经度
     * @param latitude  纬度
     * @return 逆地理编码结果
     */
    String getLocation(BigDecimal longitude, BigDecimal latitude);

}
