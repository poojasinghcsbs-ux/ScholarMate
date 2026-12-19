package com.scholarmate.notifications;

/** Sends one email. Returns true only if it was handed to the mail service. */
public interface EmailSender {

    boolean send(String to, String subject, String html, String text);

    /** False when no mail service is configured, so emails are only logged. */
    boolean isEnabled();
}
