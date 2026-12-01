package com.xunwu.leida.dto;

import java.time.OffsetDateTime;

public record MessageVO(Long id, Long itemId, String itemTitle,
                        Long senderId, String senderName,
                        Long receiverId, String receiverName,
                        String content, Boolean isRead, OffsetDateTime createdAt) {
}
