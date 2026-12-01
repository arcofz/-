package com.xunwu.leida.controller;

import com.xunwu.leida.common.ApiResponse;
import com.xunwu.leida.dto.LocationStatVO;
import com.xunwu.leida.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    /** 高遗失地点排行(公开) */
    @GetMapping("/locations")
    public ApiResponse<List<LocationStatVO>> locations() {
        return ApiResponse.ok(statsService.topLostLocations());
    }
}
