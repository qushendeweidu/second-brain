package com.laodeng.backend.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.laodeng.backend.common.ErrorCode;
import com.laodeng.backend.exception.ThrowUtils;
import com.laodeng.backend.service.MapService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.checkerframework.checker.units.qual.A;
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

    @Autowired
    public MapServiceImpl(@Qualifier("mapRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public String getLocation(BigDecimal longitude, BigDecimal latitude) {
        String localtion = this.restClient.get()
                .uri(url -> url.scheme("https")
                        .host("restapi.amap.com")
                        .path("/v3/geocode/regeo")
                        .queryParam("key","4ad2cac442c4f1a4e074aec705a3e156")
                        .queryParam("location", longitude + "," + latitude)
                        .build())
                .retrieve()
                .body(String.class);
        ThrowUtils.throwIf(ObjectUtil.isEmpty(localtion), ErrorCode.LOCATION_ERROR);
        return localtion;
    }
}
