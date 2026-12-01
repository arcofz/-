package com.xunwu.leida.service;

import com.xunwu.leida.mapper.ItemMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 每天 03:00 软删除过期物品,以及已完成/已取消超过 7 天的物品。
 */
@Component
public class ItemCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(ItemCleanupJob.class);
    private final ItemMapper itemMapper;

    public ItemCleanupJob(ItemMapper itemMapper) {
        this.itemMapper = itemMapper;
    }

    @Scheduled(cron = "${app.cleanup.cron:0 0 3 * * *}")
    public void cleanup() {
        int count = itemMapper.softDeleteExpired();
        log.info("定时清理完成，软删除 {} 条物品", count);
    }
}
