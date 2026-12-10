package com.xunwu.leida.dto;

import java.time.OffsetDateTime;

public record TextSearchCandidate(Long id, String title, String description, String categoryName,
                                  String locationName, OffsetDateTime eventTime, String imageUrl) {
}
