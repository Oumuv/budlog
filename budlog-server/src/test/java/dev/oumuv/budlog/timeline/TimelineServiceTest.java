package dev.oumuv.budlog.timeline;

import dev.oumuv.budlog.baby.BabyProfile;
import dev.oumuv.budlog.common.TimeService;
import dev.oumuv.budlog.diaper.DiaperService;
import dev.oumuv.budlog.feeding.FeedingRecord;
import dev.oumuv.budlog.feeding.FeedingService;
import dev.oumuv.budlog.feeding.FeedingType;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class TimelineServiceTest {
    @Test
    void recentLooksUpOnlyOldestGroupAndKeepsTies() {
        FeedingService feeding = mock(FeedingService.class);
        DiaperService diaper = mock(DiaperService.class);
        RecentTimelineMapper mapper = mock(RecentTimelineMapper.class);
        TimelineService service = new TimelineService(null, feeding, diaper, null, null, null, null,
                new TimeService(null, null), mapper);
        BabyProfile baby = new BabyProfile();
        baby.setId(1L);
        baby.setTimezone("Asia/Shanghai");
        OffsetDateTime start = OffsetDateTime.parse("2026-12-17T00:00:00+08:00");
        when(mapper.selectFeedings(eq(1L), any(), any(), eq(8))).thenReturn(Arrays.asList(
                bottle(start.plusHours(2)), bottle(start), bottle(start)));
        when(feeding.latestBefore(1L, start)).thenReturn(bottle(start.minusMinutes(35)));

        List<TimelineItemResponse> items = service.recent(baby, start.toLocalDate(), 8);
        assertThat(items).extracting(TimelineItemResponse::getMinutesSincePrevious)
                .containsExactly(120L, 35L, 35L);
        verify(feeding).latestBefore(1L, start);
        verifyNoMoreInteractions(feeding, diaper);
    }

    private FeedingRecord bottle(OffsetDateTime time) {
        FeedingRecord record = new FeedingRecord();
        record.setStartTime(time);
        record.setFeedingType(FeedingType.BREAST_BOTTLE);
        return record;
    }
}
