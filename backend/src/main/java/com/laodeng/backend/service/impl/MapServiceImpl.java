package com.laodeng.backend.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.laodeng.backend.common.ErrorCode;
import com.laodeng.backend.config.properties.MapProperties;
import com.laodeng.backend.exception.ThrowUtils;
import com.laodeng.backend.service.MapService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/11/20 08:33
 * @description 地图服务业务实现类
 */

@Log4j2
@Service
public class MapServiceImpl implements MapService {
    /** 高德地图服务专用 RestClient，用于发起逆地理编码请求 */
    private final RestClient restClient;
    /** 高德地图配置：协议、主机、路径与 Key */
    private final MapProperties mapProperties;

    @Autowired
    public MapServiceImpl(@Qualifier("mapRestClient") RestClient restClient, MapProperties mapProperties) {
        this.restClient = restClient;
        this.mapProperties = mapProperties;
    }

    @Override
    public String getAddress(BigDecimal longitude, BigDecimal latitude) {
        String result = this.restClient.get()
                .uri(url -> url.scheme(this.mapProperties.getScheme())
                        .host(this.mapProperties.getHost())
                        .path(this.mapProperties.getReverseMapUrl())
                        .queryParam("key", this.mapProperties.getKey())
                        .queryParam("location", longitude + "," + latitude)
                        .queryParam("extensions", "all")
                        .build())
                .retrieve()
                .body(String.class);
        ThrowUtils.throwIf(ObjectUtil.isEmpty(result), ErrorCode.LOCATION_ERROR);
        return result;
    }
}
