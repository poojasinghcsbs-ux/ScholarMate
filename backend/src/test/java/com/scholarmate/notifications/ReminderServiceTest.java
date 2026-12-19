package com.scholarmate.notifications;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReminderServiceTest {

    private static final int[] STEPS = {30, 7, 1};

    @Test
    void picksTheNearestStepAlreadyReached() {
        assertThat(ReminderService.threshold(31, STEPS)).isNull();
        assertThat(ReminderService.threshold(30, STEPS)).isEqualTo(30);
        assertThat(ReminderService.threshold(8, STEPS)).isEqualTo(30);
        assertThat(ReminderService.threshold(7, STEPS)).isEqualTo(7);
        assertThat(ReminderService.threshold(2, STEPS)).isEqualTo(7);
        assertThat(ReminderService.threshold(1, STEPS)).isEqualTo(1);
        assertThat(ReminderService.threshold(0, STEPS)).isEqualTo(1);
        assertThat(ReminderService.threshold(-1, STEPS)).isNull();
    }
}
