package com.scholarmate.notifications;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Runs the daily job (by default 8 am in India), and once a minute after start-up, which catches
 * up if the server was down at 8. Turned off with REMINDERS_ENABLED=false, and in tests.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.reminders.enabled", havingValue = "true", matchIfMissing = true)
public class ReminderScheduler {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    private final ReminderService reminders;
    private final TaskScheduler scheduler;
    private final Clock clock;

    public ReminderScheduler(ReminderService reminders, TaskScheduler scheduler, Clock clock) {
        this.reminders = reminders;
        this.scheduler = scheduler;
        this.clock = clock;
    }

    @Scheduled(cron = "${app.reminders.cron:0 0 8 * * *}", zone = "Asia/Kolkata")
    public void daily() {
        reminders.runDaily(LocalDate.now(clock.withZone(INDIA)));
    }

    @EventListener(ApplicationReadyEvent.class)
    public void catchUpAfterStartup() {
        scheduler.schedule(this::daily, clock.instant().plus(Duration.ofMinutes(1)));
    }
}
