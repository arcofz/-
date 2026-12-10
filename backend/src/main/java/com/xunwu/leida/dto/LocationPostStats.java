package com.xunwu.leida.dto;

public record LocationPostStats(Long locationId, String building, String floor,
                                long totalCount, long lostCount, long foundCount) {
}
