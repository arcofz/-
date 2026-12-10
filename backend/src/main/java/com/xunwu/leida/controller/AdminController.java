package com.xunwu.leida.controller;

import com.xunwu.leida.common.ApiResponse;
import com.xunwu.leida.common.PageResult;
import com.xunwu.leida.dto.CategoryRequest;
import com.xunwu.leida.dto.LocationPostStats;
import com.xunwu.leida.dto.LocationRequest;
import com.xunwu.leida.dto.StatsVO;
import com.xunwu.leida.dto.UserAdminUpdateRequest;
import com.xunwu.leida.dto.UserVO;
import com.xunwu.leida.entity.Category;
import com.xunwu.leida.entity.Location;
import com.xunwu.leida.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 后台管理接口,权限在 AdminService 统一校验
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public ApiResponse<PageResult<UserVO>> users(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.ok(adminService.users(keyword, page, pageSize));
    }

    @GetMapping("/categories")
    public ApiResponse<Map<String, List<Category>>> categories() {
        return ApiResponse.ok(Map.of("list", adminService.categories()));
    }

    @GetMapping("/locations")
    public ApiResponse<Map<String, List<Location>>> locations() {
        return ApiResponse.ok(Map.of("list", adminService.locations()));
    }

    @GetMapping("/stats")
    public ApiResponse<StatsVO> stats() {
        return ApiResponse.ok(adminService.stats());
    }

    @GetMapping("/stats/locations")
    public ApiResponse<List<LocationPostStats>> locationPostStats() {
        return ApiResponse.ok(adminService.locationPostStats());
    }

    @PostMapping("/categories")
    public ApiResponse<Void> createCategory(@Valid @RequestBody CategoryRequest req) {
        adminService.createCategory(req);
        return ApiResponse.ok(null);
    }

    @PutMapping("/categories/{id}")
    public ApiResponse<Void> updateCategory(@PathVariable long id, @Valid @RequestBody CategoryRequest req) {
        adminService.updateCategory(id, req);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/categories/{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable long id) {
        adminService.deleteCategory(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/locations")
    public ApiResponse<Void> createLocation(@Valid @RequestBody LocationRequest req) {
        adminService.createLocation(req);
        return ApiResponse.ok(null);
    }

    @PutMapping("/locations/{id}")
    public ApiResponse<Void> updateLocation(@PathVariable long id, @Valid @RequestBody LocationRequest req) {
        adminService.updateLocation(id, req);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/locations/{id}")
    public ApiResponse<Void> deleteLocation(@PathVariable long id) {
        adminService.deleteLocation(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/cleanup")
    public ApiResponse<java.util.Map<String, Integer>> cleanup() {
        return ApiResponse.ok(java.util.Map.of("deleted", adminService.cleanup()));
    }

    @PatchMapping("/users/{id}")
    public ApiResponse<UserVO> updateUser(@PathVariable long id,
                                          @Valid @RequestBody UserAdminUpdateRequest req) {
        return ApiResponse.ok(adminService.updateUser(id, req));
    }
}
