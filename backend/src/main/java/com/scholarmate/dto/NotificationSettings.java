package com.scholarmate.dto;

/**
 * What a student gets by email. In the response, {@code emailAvailable} says whether this
 * server sends email at all (false until RESEND_API_KEY is set); it is ignored on update.
 */
public record NotificationSettings(boolean emailDeadlineReminders, boolean emailNewMatches,
                                   boolean emailRenewalReminders, boolean emailStatusUpdates,
                                   Boolean emailAvailable) {
}
