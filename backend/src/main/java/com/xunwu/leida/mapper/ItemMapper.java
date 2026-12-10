package com.xunwu.leida.mapper;

import com.xunwu.leida.dto.MyClaimVO;
import com.xunwu.leida.dto.TextSearchCandidate;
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

    List<TextSearchCandidate> findTextSearchCandidates(@Param("terms") List<String> terms,
                                                       @Param("userId") Long userId,
                                                       @Param("limit") int limit);


    Item findById(@Param("id") Long id);

    Item findByIdForUpdate(@Param("id") Long id);

    int insert(Item item);

    int update(Item item);

    int softDelete(@Param("id") Long id);

    /** 当前用户对该物品的认领记录,没有则 null;认领模块复用 */
    MyClaimVO findMyClaim(@Param("itemId") Long itemId, @Param("userId") Long userId);

    /** 当前用户对该物品是否有已通过的认领;认领模块复用 */
    boolean hasApprovedClaim(@Param("itemId") Long itemId, @Param("userId") Long userId);

    Item findImageMatchSource(@Param("id") long id);

    List<Item> findImageMatchWork(@Param("engine") String engine);

    List<Item> findImageMatchCandidates(@Param("oppositeType") String oppositeType,
                                        @Param("publisherId") Long publisherId,
                                        @Param("categoryId") Long categoryId,
                                        @Param("source") Item source,
                                        @Param("engine") String engine);

    int finishImageMatch(@Param("source") Item source, @Param("engine") String engine);

    int deferImageMatch(@Param("source") Item source, @Param("engine") String engine,
                        @Param("invalidImage") boolean invalidImage);

    /** 仅更新状态(匹配确认/认领审核/交接完成时调用) */
    int updateStatus(@Param("id") Long id, @Param("status") String status);

    /** 擦亮:热度 +1、更新时间、有效期延长 30 天 */
    int bump(@Param("id") Long id);

    /** 定时清理:过期、已完成/已取消超过 7 天 */
    int softDeleteExpired();
}
