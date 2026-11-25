package com.laodeng.backend.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.laodeng.backend.common.PageResult;
import com.laodeng.backend.domain.dto.GoodsCreateDTO;
import com.laodeng.backend.domain.dto.GoodsLoadImageDTO;
import com.laodeng.backend.domain.dto.GoodsQueryDTO;
import com.laodeng.backend.domain.dto.GoodsUpdateDTO;
import com.laodeng.backend.domain.po.Goods;
import com.laodeng.backend.domain.vo.GoodsVO;
import jakarta.servlet.http.HttpServletRequest;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/11/08
 * @description 商品业务层接口
 */

public interface GoodsService extends IService<Goods> {

    /**
     * 创建商品，卖家取当前登录用户
     *
     * @param goodsCreateDTO 商品创建参数
     * @return 新商品 id
     */
    Long createGoods(GoodsCreateDTO goodsCreateDTO);

    /**
     * 更新商品信息，仅商品卖家本人或管理员可操作
     *
     * @param goodsUpdateDTO 商品更新参数
     * @return 是否更新成功
     */
    boolean updateGoods(GoodsUpdateDTO goodsUpdateDTO);

    /**
     * 删除商品，仅商品卖家本人或管理员可操作
     *
     * @param id 商品 id
     */
    void deleteGoods(Long id);

    /**
     * 按 id 查询商品详情
     *
     * @param id 商品 id
     * @return 商品视图对象
     */
    GoodsVO getGoodsVOById(Long id);

    /**
     * 分页查询商品列表，支持名称模糊匹配与卖家筛选
     *
     * @param goodsQueryDTO 查询条件与分页参数
     * @return 商品分页结果
     */
    PageResult<GoodsVO> getGoodsVOByQuery(GoodsQueryDTO goodsQueryDTO);

    /**
     * 上传商品图片并更新商品的图片地址
     *
     * @param goodsLoadImageDTO 商品 id 与待上传的图片文件
     * @param httpServletRequest 当前 HTTP 请求，用于校验操作人身份
     * @return 上传后的图片访问地址
     */
    String uploadGoodsImage(GoodsLoadImageDTO goodsLoadImageDTO, HttpServletRequest httpServletRequest);
}
