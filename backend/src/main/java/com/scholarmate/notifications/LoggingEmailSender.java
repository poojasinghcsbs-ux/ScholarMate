package com.scholarmate.notifications;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Used when RESEND_API_KEY isn't set: nothing is sent, and the email is noted in the log. */
public class LoggingEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailSender.class);

    @Override
    public boolean send(String to, String subject, String html, String text) {
        log.info("Email not sent (RESEND_API_KEY is not set): \"{}\"", subject);
        return false;
    }

    @Override
    public boolean isEnabled() {
        return false;
    }
}
