package com.xunwu.leida.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LocationRequest(
        @NotBlank(message = "楼栋不能为空")
        @Size(max = 64, message = "楼栋不能超过 64 字")
        String building,
        @Size(max = 16, message = "楼层不能超过 16 字")
        String floor,
        Long parentId) {
}
