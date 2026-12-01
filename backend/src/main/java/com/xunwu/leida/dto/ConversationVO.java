package com.xunwu.leida.dto;

import java.time.OffsetDateTime;

public record ConversationVO(Long itemId, String itemTitle,
                             Long otherUserId, String otherName,
                             String lastContent, OffsetDateTime lastAt, long unread) {
}
