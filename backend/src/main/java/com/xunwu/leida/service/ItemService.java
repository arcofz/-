package com.xunwu.leida.service;

import com.xunwu.leida.common.BizException;
import com.xunwu.leida.common.PageResult;
import com.xunwu.leida.dto.ItemCreateRequest;
import com.xunwu.leida.dto.ItemDetailVO;
import com.xunwu.leida.dto.ItemUpdateRequest;
import com.xunwu.leida.dto.ItemVO;
import com.xunwu.leida.dto.MyClaimVO;
import com.xunwu.leida.entity.Item;
import com.xunwu.leida.entity.User;
import com.xunwu.leida.mapper.CategoryMapper;
import com.xunwu.leida.mapper.ItemMapper;
import com.xunwu.leida.mapper.LocationMapper;
import com.xunwu.leida.mapper.UserMapper;
import com.xunwu.leida.security.CurrentUser;
import com.xunwu.leida.security.UserContext;
import com.xunwu.leida.util.ContactMasker;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class ItemService {

    private final ItemMapper itemMapper;
    private final CategoryMapper categoryMapper;
    private final LocationMapper locationMapper;
    private final UserMapper userMapper;
    private final AiImageService aiImageService;

    public ItemService(ItemMapper itemMapper, CategoryMapper categoryMapper,
                       LocationMapper locationMapper, UserMapper userMapper,
                       AiImageService aiImageService) {
        this.itemMapper = itemMapper;
        this.categoryMapper = categoryMapper;
        this.locationMapper = locationMapper;
        this.userMapper = userMapper;
        this.aiImageService = aiImageService;
    }

    public PageResult<ItemVO> list(String keyword, String type, Long categoryId, Long locationId, String zone, int page, int pageSize) {
        if (type != null && !type.isEmpty() && !type.equals("lost") && !type.equals("found")) {
            throw new BizException(400, "type 只允许 lost 或 found");
        }
        if (zone != null && !zone.isEmpty() && !zone.equals("general") && !zone.equals("student_card")) {
            throw new BizException(400, "zone 只允许 general 或 student_card");
        }
        // 分页参数兜底:page 最小 1,pageSize 默认 10、上限 50
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 50);
        CurrentUser viewer = UserContext.get();
        long total = itemMapper.count(keyword, type, categoryId, locationId, zone);
        List<ItemVO> list = itemMapper
                .findPage(keyword, type, categoryId, locationId, zone, (safePage - 1) * safePageSize, safePageSize)
                .stream()
                .map(item -> ItemVO.from(item, visibleContact(item, viewer)))
                .toList();
        return new PageResult<>(list, total, safePage, safePageSize);
    }

    public ItemDetailVO create(ItemCreateRequest req) {
        CurrentUser user = UserContext.require();
        validateRefs(req.categoryId(), req.locationId());
        Item item = new Item();
        item.setPublisherId(user.id());
        item.setTitle(req.title().trim());
        item.setDescription(req.description());
        item.setType(req.type());
        item.setCategoryId(req.categoryId());
        item.setLocationId(req.locationId());
        item.setEventTime(req.eventTime());
        item.setImageUrl(req.imageUrl());
        String zone = req.zone() == null || req.zone().isBlank() ? "general" : req.zone();
        requireZonePermission(user, zone);
        item.setZone(zone);
        itemMapper.insert(item);
        aiImageService.extractAsync(item.getId(), item.getImageUrl(),
                item.getTitle() + " " + (item.getDescription() == null ? "" : item.getDescription()));
        return detail(item.getId());
    }

    public ItemDetailVO detail(long id) {
        Item item = requireItem(id);
        CurrentUser viewer = UserContext.get();
        MyClaimVO myClaim = viewer == null ? null : itemMapper.findMyClaim(id, viewer.id());
        return ItemDetailVO.from(item, visibleContact(item, viewer), myClaim);
    }

    public ItemDetailVO update(long id, ItemUpdateRequest req) {
        CurrentUser user = UserContext.require();
        Item item = requireItem(id);
        String oldImage = item.getImageUrl();
        requireOwnerOrAdmin(item, user);
        if ("completed".equals(item.getStatus()) || "cancelled".equals(item.getStatus())) {
            throw new BizException(409, "已完成或已取消的物品不能编辑");
        }
        validateRefs(req.categoryId(), req.locationId());
        item.setTitle(req.title().trim());
        item.setDescription(req.description());
        item.setCategoryId(req.categoryId());
        item.setLocationId(req.locationId());
        item.setEventTime(req.eventTime());
        item.setImageUrl(req.imageUrl());
        String zone = req.zone() == null || req.zone().isBlank() ? item.getZone() : req.zone();
        requireZonePermission(user, zone);
        item.setZone(zone);
        itemMapper.update(item);
        if (req.imageUrl() != null && !req.imageUrl().equals(oldImage)) {
            aiImageService.extractAsync(id, req.imageUrl(),
                    item.getTitle() + " " + (item.getDescription() == null ? "" : item.getDescription()));
        }
        return detail(id);
    }

    public void delete(long id) {
        CurrentUser user = UserContext.require();
        Item item = requireItem(id);
        requireOwnerOrAdmin(item, user);
        // WHERE 已带 deleted_at IS NULL,并发重复删除时影响行数为 0
        if (itemMapper.softDelete(id) == 0) {
            throw new BizException(404, "物品不存在");
        }
    }

    private Item requireItem(long id) {
        Item item = itemMapper.findById(id);
        if (item == null) {
            throw new BizException(404, "物品不存在");
        }
        return item;
    }

    private void requireOwnerOrAdmin(Item item, CurrentUser user) {
        if (!item.getPublisherId().equals(user.id()) && !"admin".equals(user.role())) {
            throw new BizException(403, "只有发布者或管理员可以操作");
        }
    }

    public ItemDetailVO bump(long id) {
        CurrentUser user = UserContext.require();
        Item item = requireItem(id);
        requireOwnerOrAdmin(item, user);
        OffsetDateTime last = item.getLastBumpedAt();
        if (last != null && last.isAfter(OffsetDateTime.now().minusHours(24))) {
            throw new BizException(409, "24 小时内只能擦亮一次");
        }
        itemMapper.bump(id);
        return detail(id);
    }

    private void requireZonePermission(CurrentUser user, String zone) {
        if (!"student_card".equals(zone) || "admin".equals(user.role())) {
            return;
        }
        User dbUser = userMapper.findById(user.id());
        if (dbUser == null || !Boolean.TRUE.equals(dbUser.getStudentVerified())) {
            throw new BizException(403, "学生卡专区仅限已认证学生发布");
        }
    }

    private void validateRefs(Long categoryId, Long locationId) {
        if (categoryId != null && !categoryMapper.existsById(categoryId)) {
            throw new BizException(400, "分类不存在");
        }
        if (locationId != null && !locationMapper.existsById(locationId)) {
            throw new BizException(400, "地点不存在");
        }
    }

    /**
     * 契约第 4 节:匿名 null;发布者本人/管理员/认领已通过给完整值;其余脱敏
     */
    private String visibleContact(Item item, CurrentUser viewer) {
        if (viewer == null) {
            return null;
        }
        boolean fullAccess = item.getPublisherId().equals(viewer.id()) || "admin".equals(viewer.role())
                || itemMapper.hasApprovedClaim(item.getId(), viewer.id());
        return ContactMasker.visible(item.getPublisherContact(), true, fullAccess);
    }
}
