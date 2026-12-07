package com.xunwu.leida.service;

import com.xunwu.leida.common.BizException;
import com.xunwu.leida.entity.Item;
import com.xunwu.leida.mapper.ItemMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ImageMatchJob {

    private final ItemMapper itemMapper;
    private final VisualMatchClient visualMatcher;
    private final MatchService matchService;

    public ImageMatchJob(ItemMapper itemMapper, VisualMatchClient visualMatcher, MatchService matchService) {
        this.itemMapper = itemMapper;
        this.visualMatcher = visualMatcher;
        this.matchService = matchService;
    }

    @Scheduled(fixedDelayString = "${app.image-match.worker-delay-ms:5000}")
    public void scoreImages() {
        if (!visualMatcher.isConfigured()) {
            return;
        }
        String engine = visualMatcher.engine();
        for (Item item : itemMapper.findImageMatchWork(engine)) {
            try {
                matchService.scoreNewPairs(item);
            } catch (BizException e) {
                if (e.getCode() != 400 && e.getCode() != 503) {
                    throw e;
                }
                itemMapper.deferImageMatch(item, engine, e.getCode() == 400);
                if (e.getCode() == 503) {
                    return;
                }
                continue;
            }
            matchService.recommend(item);
        }
    }
}
