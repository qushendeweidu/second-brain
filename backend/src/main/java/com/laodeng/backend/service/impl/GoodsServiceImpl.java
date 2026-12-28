package com.laodeng.backend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.laodeng.backend.annotation.HotDataDefend;
import com.laodeng.backend.annotation.HotDataEvict;
import com.laodeng.backend.common.ErrorCode;
import com.laodeng.backend.common.PageResult;
import com.laodeng.backend.domain.dto.*;
import com.laodeng.backend.domain.po.Goods;
import com.laodeng.backend.domain.vo.GoodsVO;
import com.laodeng.backend.exception.ThrowUtils;
import com.laodeng.backend.mapper.GoodsMapper;
import com.laodeng.backend.service.GoodsService;
import com.laodeng.backend.utils.MinIOUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/11/08
 * @description 商品业务层实现类
 */

@Log4j2
@Service
@RequiredArgsConstructor
public class GoodsServiceImpl extends ServiceImpl<GoodsMapper, Goods> implements GoodsService {
    /** MinIO 工具类，用于上传商品图片 */
    private final MinIOUtils minIOUtils;
    private final static String PREFIX = "goods";

    /**
     * 创建商品：卖家从当前登录态获取，忽略请求体中的卖家字段，防止伪造归属。
     *
     * @param goodsCreateDTO 商品创建参数
     * @return 新商品 id
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createGoods(GoodsCreateDTO goodsCreateDTO) {
        Goods goods = new Goods();
        BeanUtil.copyProperties(goodsCreateDTO, goods);
        goods.setSellerUserId((Long) getAuthentication().getPrincipal());
        // 新建商品默认上架，由卖家通过更新接口调整上下架
        goods.setStatus(1);
        boolean saved = this.save(goods);
        ThrowUtils.throwIf(!saved, ErrorCode.OPERATION_ERROR);
        return goods.getId();
    }

    /**
     * 更新商品：仅更新非空字段；仅卖家本人或 ADMIN 可操作。
     *
     * @param goodsUpdateDTO 商品更新参数
     * @return 是否更新成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @HotDataEvict(prefix = GoodsServiceImpl.PREFIX,key = "goodsUpdateDTO.id")
    public boolean updateGoods(GoodsUpdateDTO goodsUpdateDTO) {
        Goods existing = getExistingGoods(goodsUpdateDTO.getId());
        checkOwner(existing);
        ThrowUtils.throwIf(
                ObjectUtil.isEmpty(goodsUpdateDTO.getName())
                        && ObjectUtil.isEmpty(goodsUpdateDTO.getPrice())
                        && ObjectUtil.isEmpty(goodsUpdateDTO.getStock())
                        && ObjectUtil.isEmpty(goodsUpdateDTO.getStatus())
                        && ObjectUtil.isEmpty(goodsUpdateDTO.getImage())
                        && ObjectUtil.isEmpty(goodsUpdateDTO.getDescription()),
                ErrorCode.PARAMS_EMPTY_ERROR);
        Goods update = new Goods();
        BeanUtil.copyProperties(goodsUpdateDTO, update);
        boolean updated = this.updateById(update);
        ThrowUtils.throwIf(!updated, ErrorCode.OPERATION_ERROR);
        return true;
    }

    /**
     * 删除商品：仅卖家本人或 ADMIN 可操作。
     *
     * @param id 商品 id
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @HotDataEvict(prefix = GoodsServiceImpl.PREFIX,key = "id")
    public void deleteGoods(Long id) {
        Goods existing = getExistingGoods(id);
        checkOwner(existing);
        boolean removed = this.removeById(id);
        ThrowUtils.throwIf(!removed, ErrorCode.OPERATION_ERROR);
    }

    /**
     * 按 id 查询商品详情。
     *
     * @param id 商品 id
     * @return 商品 VO
     */
    @Override
    @HotDataDefend(prefix = GoodsServiceImpl.PREFIX,key = "id")
    public GoodsVO getGoodsVOById(Long id) {
        Goods goods = getExistingGoods(id);
        return toVO(goods);
    }

    /**
     * 分页查询商品：支持名称模糊匹配、卖家与状态筛选，按创建时间倒序。
     * 未指定状态时仅返回上架且有库存的在售商品，下架或售罄商品不对外展示。
     *
     * @param goodsQueryDTO 查询条件与分页参数
     * @return 分页结果
     */
    @Override
    public PageResult<GoodsVO> getGoodsVOByQuery(GoodsQueryDTO goodsQueryDTO) {
        PageDTO pageDTO = goodsQueryDTO.getPageDTO();
        long pageNum = ObjectUtil.isEmpty(pageDTO)
                || ObjectUtil.isEmpty(pageDTO.getPageNum())
                || pageDTO.getPageNum() < 1
                || pageDTO.getPageNum() > 100
                ? 1 : pageDTO.getPageNum();
        long pageSize = ObjectUtil.isEmpty(pageDTO)
                || ObjectUtil.isEmpty(pageDTO.getPageSize())
                || pageDTO.getPageSize() < 1
                || pageDTO.getPageSize() > 100
                ? 10 : pageDTO.getPageSize();

        LambdaQueryWrapper<Goods> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(ObjectUtil.isNotEmpty(goodsQueryDTO.getName()), Goods::getName, goodsQueryDTO.getName())
                .eq(ObjectUtil.isNotEmpty(goodsQueryDTO.getSellerUserId()), Goods::getSellerUserId, goodsQueryDTO.getSellerUserId())
                .orderByDesc(Goods::getCreateTime);
        if (ObjectUtil.isEmpty(goodsQueryDTO.getStatus())) {
            queryWrapper.eq(Goods::getStatus, 1).gt(Goods::getStock, 0);
        } else {
            queryWrapper.eq(Goods::getStatus, goodsQueryDTO.getStatus());
        }

        Page<Goods> page = this.page(new Page<>(pageNum, pageSize), queryWrapper);
        List<GoodsVO> records = page.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 将商品实体转为视图对象，id 类字段统一转字符串返回，避免前端 JS 精度丢失
     *
     * @param goods 商品实体
     * @return 商品视图对象
     */
    private GoodsVO toVO(Goods goods) {
        GoodsVO goodsVO = BeanUtil.copyProperties(goods, GoodsVO.class);
        goodsVO.setId(ObjectUtil.isEmpty(goods.getId()) ? null : String.valueOf(goods.getId()));
        goodsVO.setSellerUserId(ObjectUtil.isEmpty(goods.getSellerUserId()) ? null : String.valueOf(goods.getSellerUserId()));
        return goodsVO;
    }

    /**
     * 上传商品图片：校验商品归属后，将图片 URL 以逗号分隔的形式追加到现有图片列表。
     *
     * @param goodsLoadImageDTO  商品 id 与图片 URL 集合
     * @param httpServletRequest 当前 HTTP 请求，用于校验操作人身份
     */
    @Override
    @HotDataEvict(prefix = GoodsServiceImpl.PREFIX, key = "goodsLoadImageDTO.goodsId")
    public String uploadGoodsImage(GoodsLoadImageDTO goodsLoadImageDTO, HttpServletRequest httpServletRequest) {
        Goods goods = checkManagePermission(httpServletRequest,goodsLoadImageDTO);
        ThrowUtils.throwIf(ObjectUtil.isEmpty(goods), ErrorCode.NO_ROLE_ERROR);
        String filePath = minIOUtils.uploadFile(goodsLoadImageDTO.getFile());
        ThrowUtils.throwIf(ObjectUtil.isEmpty(filePath),ErrorCode.UPLOAD_ERROR);
        LambdaUpdateWrapper<Goods> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        lambdaUpdateWrapper.set(Goods::getImage, filePath);
        ThrowUtils.throwIf(!this.update(lambdaUpdateWrapper.eq(Goods::getId, goods.getId())),ErrorCode.UPLOAD_ERROR);
        return filePath;
    }

    /**
     * 获取存在的商品，不存在则抛异常。
     *
     * @param id 商品 id
     * @return 商品实体
     */
    private Goods getExistingGoods(Long id) {
        ThrowUtils.throwIf(ObjectUtil.isEmpty(id), ErrorCode.PARAMS_EMPTY_ERROR);
        Goods goods = this.getById(id);
        ThrowUtils.throwIf(ObjectUtil.isEmpty(goods), ErrorCode.NOT_FOUND_ERROR);
        return goods;
    }

    /**
     * 校验当前登录用户是否为商品卖家本人或 ADMIN。
     *
     * @param goods 商品实体
     */
    private void checkOwner(Goods goods) {
        Long currentUserId = (Long) getAuthentication().getPrincipal();
        boolean isAdmin = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> ObjectUtil.equal("ROLE_ADMIN", authority));
        ThrowUtils.throwIf(
                ObjectUtil.notEqual(currentUserId, goods.getSellerUserId()) && !isAdmin,
                ErrorCode.NO_AUTH_ERROR);
    }

    /**
     * 从 Spring Security 上下文获取当前登录用户 id（由 JWT 过滤器写入 principal）。
     *
     * @return 当前用户 id
     */
    private Authentication getAuthentication() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        ThrowUtils.throwIf(auth == null, ErrorCode.NOT_LOGIN_ERROR);
        return auth;
    }

    /**
     * 校验当前登录用户是否为商品卖家本人或 ADMIN
     *
     * @param httpServletRequest 当前 HTTP 请求
     * @param goodsLoadImageDTO  商品 id 与图片文件参数
     * @return 校验通过的商品实体
     */
    private Goods checkManagePermission(HttpServletRequest httpServletRequest,GoodsLoadImageDTO goodsLoadImageDTO){
        ThrowUtils.throwIf(ObjectUtil.isAllEmpty(httpServletRequest,goodsLoadImageDTO),ErrorCode.UPLOAD_ERROR);
        Goods goods=this.getById(goodsLoadImageDTO.getGoodsId());
        ThrowUtils.throwIf(ObjectUtil.isEmpty(goods),ErrorCode.NOT_FOUND_ERROR);
        Long userId = goods.getSellerUserId();
        Authentication authentication = getAuthentication();
        Long currentUserId = (Long) authentication.getPrincipal();
        boolean isAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> ObjectUtil.equal("ROLE_ADMIN", authority));
        ThrowUtils.throwIf(ObjectUtil.notEqual(currentUserId, userId) && !isAdmin, ErrorCode.NO_AUTH_ERROR);
        return goods;
    }

}
