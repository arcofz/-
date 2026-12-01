package com.xunwu.leida.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(
        @NotNull(message = "itemId 不能为空") Long itemId,
        @NotNull(message = "receiverId 不能为空") Long receiverId,
        @NotBlank(message = "消息不能为空") @Size(max = 1000, message = "消息不能超过 1000 字") String content) {
}
