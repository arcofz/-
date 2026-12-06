package com.xunwu.leida.service;

import com.xunwu.leida.common.BizException;
import com.xunwu.leida.dto.MatchVO;
import com.xunwu.leida.entity.Item;
import com.xunwu.leida.entity.Match;
import com.xunwu.leida.entity.Notification;
import com.xunwu.leida.mapper.ItemMapper;
import com.xunwu.leida.mapper.MatchMapper;
import com.xunwu.leida.mapper.NotificationMapper;
import com.xunwu.leida.security.CurrentUser;
import com.xunwu.leida.security.UserContext;
import com.xunwu.leida.util.ImageEmbedding;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class MatchService {

    private static final double MIN_SIMILARITY = 0.15;
    private static final double NOTIFY_SIMILARITY = 0.60;
    private static final int AUTOMATIC_LIMIT = 5;
    private static final int MANUAL_LIMIT = 6;
    private static final Set<String> OPEN_STATUSES = Set.of("pending", "matched");

    private final ItemMapper itemMapper;
    private final MatchMapper matchMapper;
    private final NotificationMapper notificationMapper;
    private final UploadService uploadService;
    private final ImageEncoder imageEncoder;

    public MatchService(ItemMapper itemMapper, MatchMapper matchMapper, NotificationMapper notificationMapper,
                        UploadService uploadService, ImageEncoder imageEncoder) {
        this.itemMapper = itemMapper;
        this.matchMapper = matchMapper;
        this.notificationMapper = notificationMapper;
        this.uploadService = uploadService;
        this.imageEncoder = imageEncoder;
    }

    @Transactional
    public List<MatchVO> matches(long itemId) {
        Item item = itemMapper.findImageMatchSource(itemId);
        if (item == null) {
            if (itemMapper.findById(itemId) == null) {
                throw new BizException(404, "物品不存在");
            }
            return List.of();
        }
        if (item.getImageEmbedding() == null) {
            return List.of();
        }
        List<ScoredCandidate> ranked = rank(item.getImageEmbedding(), item.getType(),
                item.getPublisherId(), item.getCategoryId(), item.getId(), AUTOMATIC_LIMIT);
        Map<Long, Match> saved = new HashMap<>();
        ranked.stream().sorted(Comparator.comparing(result -> result.item().getId()))
                .forEach(result -> saved.put(result.item().getId(), saveMatch(item, result)));

        return ranked.stream()
                .filter(result -> !"rejected".equals(saved.get(result.item().getId()).getStatus()))
                .map(result -> MatchVO.of(saved.get(result.item().getId()), result.item(),
                        result.score(), result.similarity()))
                .toList();
    }

    public List<MatchVO> searchImage(String type, Long categoryId, MultipartFile file) {
        Long userId = UserContext.require().id();
        if (!"lost".equals(type) && !"found".equals(type)) {
            throw new BizException(400, "type 只允许 lost 或 found");
        }

        byte[] embedding = imageEncoder.encode(uploadService.readQueryImage(file));
        return rank(embedding, type, userId, categoryId, null, MANUAL_LIMIT).stream()
                .map(result -> MatchVO.of(null, result.item(), result.score(), result.similarity()))
                .toList();
    }

    @Transactional
    public void recommend(Item source, byte[] embedding) {
        if (itemMapper.finishImageMatch(source) == 0) {
            return;
        }
        rank(embedding, source.getType(), source.getPublisherId(), source.getCategoryId(),
                source.getId(), AUTOMATIC_LIMIT).stream()
                .sorted(Comparator.comparing(result -> result.item().getId()))
                .forEach(result -> {
                    Match match = saveMatch(source, result);
                    if (result.similarity() >= NOTIFY_SIMILARITY && matchMapper.markImageNotified(match.getId()) == 1) {
                        Item candidate = result.item();
                        notify(source.getPublisherId(), "match", imageMatchMessage(source, candidate));
                        notify(candidate.getPublisherId(), "match", imageMatchMessage(candidate, source));
                    }
                });
    }

    private String imageMatchMessage(Item ownItem, Item candidate) {
        return "你发布的「" + ownItem.getTitle() + "」发现了一条相似线索「"
                + candidate.getTitle() + "」，可在物品详情中核对照片。";
    }

    private List<ScoredCandidate> rank(byte[] embedding, String type, Long publisherId,
                                       Long categoryId, Long sourceId, int limit) {
        String oppositeType = "lost".equals(type) ? "found" : "lost";
        float[] source = ImageEmbedding.decode(embedding);
        return itemMapper.findImageMatchCandidates(oppositeType, publisherId, categoryId, sourceId).stream()
                .map(candidate -> new ScoredCandidate(candidate,
                        ImageEmbedding.cosine(source, ImageEmbedding.decode(candidate.getImageEmbedding()))))
                .filter(result -> result.similarity() > MIN_SIMILARITY)
                .sorted(Comparator.comparingDouble(ScoredCandidate::similarity).reversed()
                        .thenComparing(result -> result.item().getId()))
                .limit(limit)
                .toList();
    }

    private Match saveMatch(Item source, ScoredCandidate result) {
        boolean sourceIsLost = "lost".equals(source.getType());
        Long lostId = sourceIsLost ? source.getId() : result.item().getId();
        Long foundId = sourceIsLost ? result.item().getId() : source.getId();
        return matchMapper.upsert(lostId, foundId, result.score());
    }

    private record ScoredCandidate(Item item, double similarity) {
        BigDecimal score() {
            return BigDecimal.valueOf(similarity * 100).setScale(2, RoundingMode.HALF_UP);
        }
    }

    @Transactional
    public void confirm(long matchId) {
        decide(matchId, true);
    }

    @Transactional
    public void reject(long matchId) {
        decide(matchId, false);
    }

    private void decide(long matchId, boolean confirm) {
        CurrentUser user = UserContext.require();
        Match match = matchMapper.findById(matchId);
        if (match == null) {
            throw new BizException(404, "匹配记录不存在");
        }
        // 按物品 ID 顺序加锁，避免确认与认领审核互相覆盖状态。
        long firstId = Math.min(match.getLostItemId(), match.getFoundItemId());
        long secondId = Math.max(match.getLostItemId(), match.getFoundItemId());
        Item first = itemMapper.findByIdForUpdate(firstId);
        Item second = itemMapper.findByIdForUpdate(secondId);
        Item lostItem = firstId == match.getLostItemId() ? first : second;
        Item foundItem = firstId == match.getLostItemId() ? second : first;
        if (lostItem == null || foundItem == null) {
            throw new BizException(404, "匹配关联的物品不存在");
        }
        // 契约第 8 节:仅失主(lost item 发布者)或管理员可确认/拒绝
        if (!lostItem.getPublisherId().equals(user.id()) && !"admin".equals(user.role())) {
            throw new BizException(403, "只有失主或管理员可以操作");
        }
        if (!"pending".equals(match.getStatus())) {
            throw new BizException(409, "该匹配已处理");
        }
        if (confirm && (!OPEN_STATUSES.contains(lostItem.getStatus()) || !OPEN_STATUSES.contains(foundItem.getStatus()))) {
            throw new BizException(409, "物品已结束寻找，无法确认匹配");
        }
        // WHERE 带 pending 条件,并发下影响行数为 0 视为冲突
        if (matchMapper.updateStatus(matchId, confirm ? "confirmed" : "rejected") == 0) {
            throw new BizException(409, "该匹配已处理");
        }
        if (confirm) {
            itemMapper.updateStatus(lostItem.getId(), "matched");
            itemMapper.updateStatus(foundItem.getId(), "matched");
        }
        notify(foundItem.getPublisherId(), confirm ? "match_confirmed" : "match_rejected",
                confirm ? "失主已确认「" + foundItem.getTitle() + "」与「" + lostItem.getTitle() + "」的匹配"
                        : "失主已拒绝「" + foundItem.getTitle() + "」与「" + lostItem.getTitle() + "」的匹配");
    }

    private void notify(Long userId, String type, String content) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setContent(content);
        notificationMapper.insert(n);
    }
}
