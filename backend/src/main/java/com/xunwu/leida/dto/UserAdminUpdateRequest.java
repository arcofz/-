package com.xunwu.leida.dto;

import jakarta.validation.constraints.Pattern;

public record UserAdminUpdateRequest(
        @Pattern(regexp = "student|admin", message = "role 只允许 student 或 admin")
        String role,
        Boolean studentVerified) {
}
