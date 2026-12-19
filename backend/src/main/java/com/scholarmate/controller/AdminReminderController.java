package com.scholarmate.controller;

import com.scholarmate.notifications.ReminderService;
import com.scholarmate.service.ScholarshipService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Runs the daily reminder job now. Safe to repeat: nothing is sent twice. */
@RestController
public class AdminReminderController {

    private final ReminderService reminders;
    private final ScholarshipService scholarships;

    public AdminReminderController(ReminderService reminders, ScholarshipService scholarships) {
        this.reminders = reminders;
        this.scholarships = scholarships;
    }

    @PostMapping("/api/admin/reminders/run")
    @PreAuthorize("hasRole('ADMIN')")
    public ReminderService.Summary run() {
        return reminders.runDaily(scholarships.today());
    }
}
