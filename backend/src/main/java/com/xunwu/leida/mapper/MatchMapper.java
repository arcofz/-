package com.xunwu.leida.mapper;

import com.xunwu.leida.entity.Item;
import com.xunwu.leida.entity.Match;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

public interface MatchMapper {

    /** upsert:唯一键冲突时更新分数，保留处理状态,返回行(含 id) */
    Match upsert(@Param("lostItemId") Long lostItemId,
                 @Param("foundItemId") Long foundItemId,
                 @Param("score") BigDecimal score);

    int saveImageScore(@Param("lost") Item lost, @Param("found") Item found,
                       @Param("engine") String engine, @Param("similarity") double similarity);

    int markImageNotified(@Param("id") Long id);

    Match findById(@Param("id") Long id);

    /** 仅 pending 状态可流转;返回影响行数,0 表示已被处理 */
    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
