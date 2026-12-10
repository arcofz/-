package com.xunwu.leida.controller;

import com.xunwu.leida.common.ApiResponse;
import com.xunwu.leida.service.TextSearchService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TextSearchController {

    private final TextSearchService searchService;

    public TextSearchController(TextSearchService searchService) {
        this.searchService = searchService;
    }

    @PostMapping("/api/matches/text-search")
    public ApiResponse<TextSearchService.SearchResult> search(@Valid @RequestBody SearchRequest request) {
        return ApiResponse.ok(searchService.search(request.description()));
    }

    public record SearchRequest(@NotBlank(message = "请描述要找的物品")
                                @Size(max = 300, message = "描述最多 300 字") String description) {
    }
}
