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
import com.xunwu.leida.util.MatchPhoto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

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
    private final VisualMatchClient visualMatcher;

    public MatchService(ItemMapper itemMapper, MatchMapper matchMapper, NotificationMapper notificationMapper,
                        UploadService uploadService, VisualMatchClient visualMatcher) {
        this.itemMapper = itemMapper;
        this.matchMapper = matchMapper;
        this.notificationMapper = notificationMapper;
        this.uploadService = uploadService;
        this.visualMatcher = visualMatcher;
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
        List<ScoredCandidate> ranked = cachedRanking(item);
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

        if (!visualMatcher.isConfigured()) {
            throw new BizException(503, "图像匹配服务尚未配置");
        }
        String reference = MatchPhoto.prepare(uploadService.readQueryImage(file));
        List<Item> candidates = itemMapper.findImageMatchCandidates(oppositeType(type), userId, categoryId, null, null);
        List<ScoredCandidate> scored = new ArrayList<>();
        compare(reference, candidates, scored::add);
        return rank(scored, MANUAL_LIMIT).stream()
                .map(result -> MatchVO.of(null, result.item(), result.score(), result.similarity()))
                .toList();
    }

    public void scoreNewPairs(Item source) {
        List<Item> pending = candidatesFor(source).stream()
                .filter(candidate -> candidate.getImageSimilarity() == null)
                .toList();
        if (pending.isEmpty()) {
            return;
        }
        String reference = MatchPhoto.prepare(uploadService.readStoredImage(source.getImageUrl()));
        boolean lostSource = "lost".equals(source.getType());
        compare(reference, pending, result -> {
            Item candidate = result.item();
            Item lost = lostSource ? source : candidate;
            Item found = lostSource ? candidate : source;
            matchMapper.saveImageScore(lost, found, visualMatcher.engine(), result.similarity());
        });
    }

    @Transactional
    public void recommend(Item source) {
        if (itemMapper.finishImageMatch(source, visualMatcher.engine()) == 0) {
            return;
        }
        cachedRanking(source).stream()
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

    private List<Item> candidatesFor(Item source) {
        return itemMapper.findImageMatchCandidates(oppositeType(source.getType()), source.getPublisherId(),
                source.getCategoryId(), source, visualMatcher.engine());
    }

    private String oppositeType(String type) {
        return "lost".equals(type) ? "found" : "lost";
    }

    private List<ScoredCandidate> cachedRanking(Item source) {
        List<ScoredCandidate> scored = candidatesFor(source).stream()
                .filter(candidate -> candidate.getImageSimilarity() != null)
                .map(candidate -> new ScoredCandidate(candidate, candidate.getImageSimilarity()))
                .toList();
        return rank(scored, AUTOMATIC_LIMIT);
    }

    private List<ScoredCandidate> rank(List<ScoredCandidate> scored, int limit) {
        return scored.stream()
                .filter(result -> result.similarity() > MIN_SIMILARITY)
                .sorted(Comparator.comparingDouble(ScoredCandidate::similarity).reversed()
                        .thenComparing(result -> result.item().getId()))
                .limit(limit)
                .toList();
    }

    private void compare(String reference, List<Item> candidates, Consumer<ScoredCandidate> accept) {
        List<Item> batch = new ArrayList<>();
        List<String> photos = new ArrayList<>();
        for (Item item : candidates) {
            try {
                photos.add(MatchPhoto.prepare(uploadService.readStoredImage(item.getImageUrl())));
            } catch (BizException e) {
                if (e.getCode() != 400) {
                    throw e;
                }
                continue;
            }
            batch.add(item);
            if (batch.size() == VisualMatchClient.BATCH_SIZE) {
                scoreBatch(reference, batch, photos, accept);
                batch.clear();
                photos.clear();
            }
        }
        if (!batch.isEmpty()) {
            scoreBatch(reference, batch, photos, accept);
        }
    }

    private void scoreBatch(String reference, List<Item> batch, List<String> photos, Consumer<ScoredCandidate> accept) {
        List<Double> scores = visualMatcher.compare(reference, photos);
        for (int i = 0; i < batch.size(); i++) {
            accept.accept(new ScoredCandidate(batch.get(i), scores.get(i)));
        }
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
