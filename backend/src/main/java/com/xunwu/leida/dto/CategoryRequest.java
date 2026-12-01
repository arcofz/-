package com.xunwu.leida.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "分类名不能为空")
        @Size(max = 64, message = "分类名不能超过 64 字")
        String name) {
}
