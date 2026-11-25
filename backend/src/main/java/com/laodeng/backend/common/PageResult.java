package com.laodeng.backend.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author laodeng
 * @version v1.0
 * @date 2026/8/13 21:47
 * @description 分页结果类
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /** 当前页数据 */
    private List<T> records;
    /** 全部数据数量 */
    private long total;
    /** 当前页码 */
    private long pageNum;
    /** 每页条数 */
    private long pageSize;
    /** 总页数 */
    private long pages;


    /**
     * 由分页数据构造分页结果，并计算总页数
     *
     * @param records  当前页数据列表
     * @param total    全部数据数量
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 计算好总页数的分页结果
     */
    public static <T> PageResult<T> of(List<T> records, long total, long pageNum, long pageSize)
    {
        return PageResult.<T>builder()
                .records(records)
                .total(total)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .pages(pageSize == 0 ? 0 : (total + pageSize - 1) / pageSize) // 因为java整数除法会直接忽略小数
                .build();
    }
}
