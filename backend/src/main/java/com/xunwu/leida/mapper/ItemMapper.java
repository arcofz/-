package com.xunwu.leida.mapper;

import com.xunwu.leida.dto.MyClaimVO;
import com.xunwu.leida.entity.Item;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ItemMapper {

    List<Item> findPage(@Param("keyword") String keyword,
                        @Param("type") String type,
                        @Param("categoryId") Long categoryId,
                        @Param("locationId") Long locationId,
                        @Param("zone") String zone,
                        @Param("offset") int offset,
                        @Param("limit") int limit);

    long count(@Param("keyword") String keyword,
               @Param("type") String type,
               @Param("categoryId") Long categoryId,
               @Param("locationId") Long locationId,
               @Param("zone") String zone);


    Item findById(@Param("id") Long id);

    Item findByIdForUpdate(@Param("id") Long id);

    int insert(Item item);

    int update(Item item);

    int softDelete(@Param("id") Long id);

    /** 当前用户对该物品的认领记录,没有则 null;认领模块复用 */
    MyClaimVO findMyClaim(@Param("itemId") Long itemId, @Param("userId") Long userId);

    /** 当前用户对该物品是否有已通过的认领;认领模块复用 */
    boolean hasApprovedClaim(@Param("itemId") Long itemId, @Param("userId") Long userId);

    /** 匹配候选:相反 type、未删、非 cancelled/completed,排除自身 */
    List<Item> findMatchCandidates(@Param("id") Long id, @Param("type") String type);

    /** 仅更新状态(匹配确认/认领审核/交接完成时调用) */
    int updateStatus(@Param("id") Long id, @Param("status") String status);

    /** AI 识图结果 */
    int updateAi(@Param("id") Long id, @Param("keywords") String keywords, @Param("status") String status);

    /** 擦亮:热度 +1、更新时间、有效期延长 30 天 */
    int bump(@Param("id") Long id);

    /** 定时清理:过期、已完成/已取消超过 7 天 */
    int softDeleteExpired();
}
