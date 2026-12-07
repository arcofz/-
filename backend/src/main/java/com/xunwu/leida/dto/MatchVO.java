package com.xunwu.leida.dto;

import com.xunwu.leida.entity.Item;
import com.xunwu.leida.entity.Match;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * GET /items/{id}/matches 数组元素:候选物品及图像相似度，手动搜索没有配对记录。
 * id 是 match id,otherId/otherTitle/otherDescription 是候选物品,供前端直接渲染和确认/拒绝。
 */
public record MatchVO(Long id, Long lostItemId, Long foundItemId,
                      Long otherId, String otherTitle, String otherDescription, String otherType,
                      Long categoryId, String categoryName, Long locationId, String locationName,
                      OffsetDateTime eventTime, String imageUrl,
                      BigDecimal score, double similarity, List<String> reasons, String status) {

    public static MatchVO of(Match match, Item candidate, BigDecimal score, double similarity) {
        return new MatchVO(match == null ? null : match.getId(),
                match == null ? null : match.getLostItemId(), match == null ? null : match.getFoundItemId(),
                candidate.getId(), candidate.getTitle(), candidate.getDescription(), candidate.getType(),
                candidate.getCategoryId(), candidate.getCategoryName(),
                candidate.getLocationId(), candidate.getLocationName(),
                candidate.getEventTime(), candidate.getImageUrl(),
                score, similarity, List.of("视觉模型图像匹配"), match == null ? null : match.getStatus());
    }
}
