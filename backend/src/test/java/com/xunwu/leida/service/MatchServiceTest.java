package com.xunwu.leida.service;

import com.xunwu.leida.dto.MatchVO;
import com.xunwu.leida.entity.Item;
import com.xunwu.leida.entity.Match;
import com.xunwu.leida.entity.Notification;
import com.xunwu.leida.mapper.ItemMapper;
import com.xunwu.leida.mapper.MatchMapper;
import com.xunwu.leida.mapper.NotificationMapper;
import com.xunwu.leida.security.CurrentUser;
import com.xunwu.leida.security.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MatchServiceTest {

    private static final String ENGINE = "vision-test";

    private final ItemMapper items = mock(ItemMapper.class);
    private final MatchMapper matches = mock(MatchMapper.class);
    private final NotificationMapper notifications = mock(NotificationMapper.class);
    private final UploadService uploads = mock(UploadService.class);
    private final VisualMatchClient model = mock(VisualMatchClient.class);
    private final MatchService service = new MatchService(items, matches, notifications, uploads, model);

    @BeforeEach
    void setEngine() {
        when(model.engine()).thenReturn(ENGINE);
    }

    @AfterEach
    void clearUser() {
        UserContext.clear();
    }

    @Test
    void manualSearchRanksAcrossBatchesAndLimitsResultsWithoutWritingMatches() throws IOException {
        UserContext.set(new CurrentUser(6L, "student"));
        byte[] photo = photo();
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", photo);
        when(uploads.readQueryImage(file)).thenReturn(photo);
        when(uploads.readStoredImage(anyString())).thenReturn(photo);
        when(model.isConfigured()).thenReturn(true);
        when(items.findImageMatchCandidates("found", 6L, 3L, null, null)).thenReturn(List.of(
                candidate(9L, null), candidate(10L, null), candidate(8L, null), candidate(7L, null),
                candidate(6L, null), candidate(5L, null), candidate(4L, null), candidate(3L, null)));
        when(model.compare(anyString(), anyList())).thenReturn(
                List.of(.15, .15001, .2, .4), List.of(.5, .7, .8, .8));

        List<MatchVO> results = service.searchImage("lost", 3L, file);

        assertEquals(List.of(3L, 4L, 5L, 6L, 7L, 8L), results.stream().map(MatchVO::otherId).toList());
        assertNull(results.getFirst().id());
        when(items.findImageMatchCandidates("found", 6L, 3L, null, null))
                .thenReturn(List.of(candidate(9L, null), candidate(10L, null)));
        when(model.compare(anyString(), anyList())).thenReturn(List.of(.15, .15001));
        List<MatchVO> boundary = service.searchImage("lost", 3L, file);
        assertEquals(List.of(10L), boundary.stream().map(MatchVO::otherId).toList());
        verifyNoInteractions(matches, notifications);
    }

    @Test
    void autoScoresOnlyUncachedPairsAndStoresTheVisualModelScore() throws IOException {
        Item source = source();
        Item cached = candidate(2L, .8);
        Item pending = candidate(3L, null);
        when(items.findImageMatchCandidates("found", 1L, 3L, source, ENGINE)).thenReturn(List.of(cached, pending));
        when(uploads.readStoredImage(anyString())).thenReturn(photo());
        when(model.compare(anyString(), anyList())).thenReturn(List.of(.1));

        service.scoreNewPairs(source);

        verify(matches).saveImageScore(source, pending, ENGINE, .1);
        verify(uploads, never()).readStoredImage(cached.getImageUrl());
        verifyNoInteractions(notifications);
    }

    @Test
    void automaticRecommendationNotifiesBothAtPointSixAndDoesNotRepeat() {
        Item source = source();
        when(items.finishImageMatch(source, ENGINE)).thenReturn(1);
        when(items.findImageMatchCandidates("found", 1L, 3L, source, ENGINE))
                .thenReturn(List.of(candidate(2L, .60), candidate(3L, .59999)));
        stubMatchUpsert();
        when(matches.markImageNotified(2L)).thenReturn(1, 0);

        service.recommend(source);
        service.recommend(source);

        ArgumentCaptor<Notification> captured = ArgumentCaptor.forClass(Notification.class);
        verify(notifications, times(2)).insert(captured.capture());
        assertEquals(List.of(1L, 2L), captured.getAllValues().stream().map(Notification::getUserId).toList());
        verify(matches, times(2)).markImageNotified(2L);
        verify(matches, never()).markImageNotified(3L);
    }

    @Test
    void automaticResultsReadAtMostFiveCachedScores() {
        Item source = source();
        when(items.findImageMatchSource(1L)).thenReturn(source);
        when(items.findImageMatchCandidates("found", 1L, 3L, source, ENGINE)).thenReturn(List.of(
                candidate(8L, .2), candidate(7L, .3), candidate(6L, .4), candidate(5L, .5),
                candidate(4L, .6), candidate(3L, .7), candidate(9L, null)));
        stubMatchUpsert();

        assertEquals(List.of(3L, 4L, 5L, 6L, 7L), service.matches(1L).stream().map(MatchVO::otherId).toList());
        verify(model, never()).compare(anyString(), anyList());
        verifyNoInteractions(notifications);
    }

    private void stubMatchUpsert() {
        when(matches.upsert(eq(1L), anyLong(), any())).thenAnswer(invocation -> {
            Match match = new Match();
            match.setId(invocation.getArgument(1));
            match.setStatus("pending");
            return match;
        });
    }

    private Item source() {
        Item item = candidate(1L, null);
        item.setType("lost");
        item.setCategoryId(3L);
        return item;
    }

    private Item candidate(long id, Double similarity) {
        Item item = new Item();
        item.setId(id);
        item.setPublisherId(id);
        item.setTitle("线索 " + id);
        item.setImageUrl("/uploads/item-" + id + ".png");
        item.setImageSimilarity(similarity);
        return item;
    }

    private byte[] photo() throws IOException {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(80, 80, BufferedImage.TYPE_INT_RGB), "png", output);
        return output.toByteArray();
    }
}
