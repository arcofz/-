package com.xunwu.leida.service;

import com.xunwu.leida.common.BizException;
import com.xunwu.leida.entity.Item;
import com.xunwu.leida.mapper.ItemMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ImageMatchJob {

    private final ItemMapper itemMapper;
    private final UploadService uploadService;
    private final ImageEncoder encoder;
    private final MatchService matchService;

    public ImageMatchJob(ItemMapper itemMapper, UploadService uploadService,
                         ImageEncoder encoder, MatchService matchService) {
        this.itemMapper = itemMapper;
        this.uploadService = uploadService;
        this.encoder = encoder;
        this.matchService = matchService;
    }

    @Scheduled(fixedDelayString = "${app.image-match.worker-delay-ms:5000}")
    public void indexImages() {
        for (Item item : itemMapper.findImageMatchWork()) {
            byte[] embedding = item.getImageEmbedding();
            if (embedding == null) {
                try {
                    embedding = encoder.encode(uploadService.readStoredImage(item.getImageUrl()));
                } catch (BizException e) {
                    if (e.getCode() == 503) {
                        return;
                    }
                    itemMapper.deferImageMatch(item);
                    continue;
                }
                if (itemMapper.storeImageEmbedding(item, embedding) == 0) {
                    continue;
                }
            }
            // 先提交特征，另一条线索并发建索引时也能查到这条。
            matchService.recommend(item, embedding);
        }
    }
}
