package com.xunwu.leida.service;

import com.xunwu.leida.common.BizException;
import com.xunwu.leida.common.PageResult;
import com.xunwu.leida.dto.CategoryRequest;
import com.xunwu.leida.dto.LocationPostStats;
import com.xunwu.leida.dto.LocationRequest;
import com.xunwu.leida.dto.StatsVO;
import com.xunwu.leida.dto.UserAdminUpdateRequest;
import com.xunwu.leida.dto.UserVO;
import com.xunwu.leida.entity.Category;
import com.xunwu.leida.entity.Location;
import com.xunwu.leida.entity.User;
import com.xunwu.leida.entity.Location;
import com.xunwu.leida.mapper.CategoryMapper;
import com.xunwu.leida.mapper.ItemMapper;
import com.xunwu.leida.mapper.LocationMapper;
import com.xunwu.leida.mapper.StatsMapper;
import com.xunwu.leida.mapper.UserMapper;
import com.xunwu.leida.security.CurrentUser;
import com.xunwu.leida.security.UserContext;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 后台管理:所有接口仅管理员可用
 */
@Service
public class AdminService {

    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;
    private final LocationMapper locationMapper;
    private final StatsMapper statsMapper;
    private final ItemMapper itemMapper;

    public AdminService(UserMapper userMapper, CategoryMapper categoryMapper,
                        LocationMapper locationMapper, StatsMapper statsMapper,
                        ItemMapper itemMapper) {
        this.userMapper = userMapper;
        this.categoryMapper = categoryMapper;
        this.locationMapper = locationMapper;
        this.statsMapper = statsMapper;
        this.itemMapper = itemMapper;
    }

    public PageResult<UserVO> users(String keyword, int page, int pageSize) {
        requireAdmin();
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 50);
        String kw = keyword == null ? null : keyword.trim();
        long total = userMapper.count(kw);
        // UserVO 不含 passwordHash
        List<UserVO> list = userMapper.findPage(kw, (safePage - 1) * safePageSize, safePageSize)
                .stream()
                .map(UserVO::from)
                .toList();
        return new PageResult<>(list, total, safePage, safePageSize);
    }

    public List<Category> categories() {
        requireAdmin();
        return categoryMapper.findAll();
    }

    public List<Location> locations() {
        requireAdmin();
        return locationMapper.findAll();
    }

    public StatsVO stats() {
        requireAdmin();
        return statsMapper.stats();
    }

    public List<LocationPostStats> locationPostStats() {
        requireAdmin();
        return statsMapper.locationPostStats();
    }

    public void createCategory(CategoryRequest req) {
        requireAdmin();
        try {
            categoryMapper.insert(req.name().trim());
        } catch (DuplicateKeyException e) {
            throw new BizException(409, "分类名已存在");
        }
    }

    public void updateCategory(long id, CategoryRequest req) {
        requireAdmin();
        try {
            if (categoryMapper.update(id, req.name().trim()) == 0) {
                throw new BizException(404, "分类不存在");
            }
        } catch (DuplicateKeyException e) {
            throw new BizException(409, "分类名已存在");
        }
    }

    public void deleteCategory(long id) {
        requireAdmin();
        if (categoryMapper.delete(id) == 0) {
            throw new BizException(404, "分类不存在");
        }
    }

    public void createLocation(LocationRequest req) {
        requireAdmin();
        validateParent(req.parentId(), null);
        Location location = new Location();
        location.setBuilding(req.building().trim());
        location.setFloor(req.floor() == null ? null : req.floor().trim());
        location.setParentId(req.parentId());
        locationMapper.insert(location);
    }

    public void updateLocation(long id, LocationRequest req) {
        requireAdmin();
        if (!locationMapper.existsById(id)) {
            throw new BizException(404, "地点不存在");
        }
        validateParent(req.parentId(), id);
        Location location = new Location();
        location.setId(id);
        location.setBuilding(req.building().trim());
        location.setFloor(req.floor() == null ? null : req.floor().trim());
        location.setParentId(req.parentId());
        locationMapper.update(location);
    }

    public void deleteLocation(long id) {
        requireAdmin();
        if (locationMapper.delete(id) == 0) {
            throw new BizException(404, "地点不存在");
        }
    }

    public UserVO updateUser(long id, UserAdminUpdateRequest req) {
        CurrentUser me = UserContext.require();
        if (!"admin".equals(me.role())) {
            throw new BizException(403, "仅管理员可访问");
        }
        User target = userMapper.findById(id);
        if (target == null) {
            throw new BizException(404, "用户不存在");
        }
        String role = req.role() == null || req.role().isBlank() ? target.getRole() : req.role();
        boolean verified = req.studentVerified() == null
                ? Boolean.TRUE.equals(target.getStudentVerified()) : req.studentVerified();
        if (me.id().equals(id) && !"admin".equals(role)) {
            throw new BizException(400, "不能取消自己的管理员权限");
        }
        userMapper.updateAdmin(id, role, verified);
        return UserVO.from(userMapper.findById(id));
    }

    public int cleanup() {
        requireAdmin();
        return itemMapper.softDeleteExpired();
    }

    private void validateParent(Long parentId, Long selfId) {
        if (parentId == null) return;
        if (selfId != null && parentId.equals(selfId)) {
            throw new BizException(400, "上级地点不能是自己");
        }
        if (!locationMapper.existsById(parentId)) {
            throw new BizException(400, "上级地点不存在");
        }
    }

    private void requireAdmin() {
        CurrentUser user = UserContext.require();
        if (!"admin".equals(user.role())) {
            throw new BizException(403, "仅管理员可访问");
        }
    }
}
