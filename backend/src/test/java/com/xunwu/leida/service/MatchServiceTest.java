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
import com.xunwu.leida.util.ImageEmbedding;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MatchServiceTest {

    private final ItemMapper items = mock(ItemMapper.class);
    private final MatchMapper matches = mock(MatchMapper.class);
    private final NotificationMapper notifications = mock(NotificationMapper.class);
    private final UploadService uploads = mock(UploadService.class);
    private final ImageEncoder encoder = mock(ImageEncoder.class);
    private final MatchService service = new MatchService(items, matches, notifications, uploads, encoder);

    @AfterEach
    void clearUser() {
        UserContext.clear();
    }

    @Test
    void manualSearchUsesStrictSimilarityAndReturnsAtMostSixWithoutWritingMatches() {
        UserContext.set(new CurrentUser(6L, "student"));
        byte[] photo = {1};
        MockMultipartFile file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", photo);
        when(uploads.readQueryImage(file)).thenReturn(photo);
        when(encoder.encode(photo)).thenReturn(vector(1, 0));
        when(items.findImageMatchCandidates("found", 6L, 3L, null)).thenReturn(List.of(
                candidate(9L, .14999), candidate(10L, .15001), candidate(8L, .2),
                candidate(7L, .4), candidate(6L, .5), candidate(5L, .7), candidate(4L, .8),
                candidate(3L, .8)));

        List<MatchVO> results = service.searchImage("lost", 3L, file);

        assertEquals(List.of(3L, 4L, 5L, 6L, 7L, 8L), results.stream().map(MatchVO::otherId).toList());
        assertNull(results.getFirst().id());
        Item exactThreshold = candidate(11L, .15);
        float[] exact = new float[ImageEmbedding.DIMENSIONS];
        exact[0] = 3;
        exact[1] = 19;
        exact[2] = 5;
        exact[3] = 2;
        exact[4] = 1;
        exactThreshold.setImageEmbedding(ImageEmbedding.encode(exact));
        when(items.findImageMatchCandidates("found", 6L, 3L, null))
                .thenReturn(List.of(candidate(9L, .14999), candidate(10L, .15001), exactThreshold));
        List<MatchVO> boundary = service.searchImage("lost", 3L, file);
        assertEquals(List.of(10L), boundary.stream().map(MatchVO::otherId).toList());
        assertTrue(boundary.getFirst().similarity() > .15);
        verifyNoInteractions(matches, notifications);
    }

    @Test
    void automaticRecommendationNotifiesBothAtPointSixAndDoesNotRepeat() {
        Item source = candidate(1L, 1);
        source.setType("lost");
        source.setCategoryId(3L);
        Item borderline = candidate(2L, .6);
        borderline.setImageEmbedding(vector(3, 4));
        when(items.finishImageMatch(source)).thenReturn(1);
        when(items.findImageMatchCandidates("found", 1L, 3L, 1L))
                .thenReturn(List.of(borderline, candidate(3L, .59999)));
        when(matches.upsert(eq(1L), anyLong(), any())).thenAnswer(invocation -> {
            Match match = new Match();
            match.setId(invocation.getArgument(1));
            return match;
        });
        when(matches.markImageNotified(2L)).thenReturn(1, 0);

        service.recommend(source, vector(1, 0));
        service.recommend(source, vector(1, 0));

        ArgumentCaptor<Notification> captured = ArgumentCaptor.forClass(Notification.class);
        verify(notifications, times(2)).insert(captured.capture());
        assertEquals(List.of(1L, 2L), captured.getAllValues().stream().map(Notification::getUserId).toList());
        verify(matches, times(2)).markImageNotified(2L);
        verify(matches, never()).markImageNotified(3L);
    }

    @Test
    void automaticResultsReturnAtMostFive() {
        Item source = candidate(1L, 1);
        source.setType("lost");
        when(items.findImageMatchSource(1L)).thenReturn(source);
        when(items.findImageMatchCandidates("found", 1L, null, 1L)).thenReturn(List.of(
                candidate(8L, .2), candidate(7L, .3), candidate(6L, .4), candidate(5L, .5),
                candidate(4L, .6), candidate(3L, .7)));
        when(matches.upsert(eq(1L), anyLong(), any())).thenAnswer(invocation -> {
            Match match = new Match();
            match.setId(invocation.getArgument(1));
            match.setStatus("pending");
            return match;
        });

        assertEquals(List.of(3L, 4L, 5L, 6L, 7L), service.matches(1L).stream().map(MatchVO::otherId).toList());
        verifyNoInteractions(notifications);
    }

    private Item candidate(long id, double similarity) {
        Item item = new Item();
        item.setId(id);
        item.setPublisherId(id);
        item.setTitle("线索 " + id);
        item.setImageEmbedding(vector(similarity, Math.sqrt(1 - similarity * similarity)));
        return item;
    }

    private byte[] vector(double first, double second) {
        float[] values = new float[ImageEmbedding.DIMENSIONS];
        values[0] = (float) first;
        values[1] = (float) second;
        return ImageEmbedding.encode(values);
    }
}
