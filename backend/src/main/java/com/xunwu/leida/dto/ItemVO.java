package com.xunwu.leida.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.xunwu.leida.entity.Item;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * 物品列表项视图;userId 是发布者 id,publisherContact 已由后端按可见性规则裁剪
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record ItemVO(Long id, String title, String description, String type, String status,
                     Long categoryId, String categoryName, Long locationId, String locationName,
                     OffsetDateTime eventTime, String imageUrl, String zone,
                     List<String> aiKeywords, String aiStatus,
                     Integer bumpCount, OffsetDateTime lastBumpedAt, OffsetDateTime expireAt,
                     Long userId, String publisherName, String publisherContact, String publisherBadge,
                     OffsetDateTime createdAt) {

    public static ItemVO from(Item item, String contact) {
        return new ItemVO(item.getId(), item.getTitle(), item.getDescription(),
                item.getType(), item.getStatus(),
                item.getCategoryId(), item.getCategoryName(),
                item.getLocationId(), item.getLocationName(),
                item.getEventTime(), item.getImageUrl(), item.getZone(),
                keywords(item.getAiKeywords()), item.getAiStatus(),
                item.getBumpCount(), item.getLastBumpedAt(), item.getExpireAt(),
                item.getPublisherId(), item.getPublisherName(), contact, badge(item.getPublisherFoundCount()),
                item.getCreatedAt());
    }

    static List<String> keywords(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        return Arrays.stream(raw.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    static String badge(Integer foundCount) {
        return foundCount != null && foundCount >= 3 ? "拾物小能手" : null;
    }
}
