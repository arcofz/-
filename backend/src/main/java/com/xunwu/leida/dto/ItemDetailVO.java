package com.xunwu.leida.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.xunwu.leida.entity.Item;

import java.time.OffsetDateTime;

/**
 * 物品详情:字段与列表一致,额外携带 myClaim。
 * ALWAYS 覆盖全局 non_null,保证 myClaim 没有认领/匿名时也返回 null
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record ItemDetailVO(Long id, String title, String description, String type, String status,
                           Long categoryId, String categoryName, Long locationId, String locationName,
                           OffsetDateTime eventTime, String imageUrl, String zone,
                           java.util.List<String> aiKeywords, String aiStatus,
                           Integer bumpCount, OffsetDateTime lastBumpedAt, OffsetDateTime expireAt,
                           Long userId, String publisherName, String publisherContact, String publisherBadge,
                           OffsetDateTime createdAt, MyClaimVO myClaim) {

    public static ItemDetailVO from(Item item, String contact, MyClaimVO myClaim) {
        return new ItemDetailVO(item.getId(), item.getTitle(), item.getDescription(),
                item.getType(), item.getStatus(),
                item.getCategoryId(), item.getCategoryName(),
                item.getLocationId(), item.getLocationName(),
                item.getEventTime(), item.getImageUrl(), item.getZone(),
                ItemVO.keywords(item.getAiKeywords()), item.getAiStatus(),
                item.getBumpCount(), item.getLastBumpedAt(), item.getExpireAt(),
                item.getPublisherId(), item.getPublisherName(), contact, ItemVO.badge(item.getPublisherFoundCount()),
                item.getCreatedAt(), myClaim);
    }
}
