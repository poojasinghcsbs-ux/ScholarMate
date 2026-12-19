package com.scholarmate.notifications;

import com.scholarmate.entity.Notification;
import com.scholarmate.entity.NotificationType;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class EmailTemplatesTest {

    private final EmailTemplates templates = new EmailTemplates("https://scholarmate.example/");

    @Test
    void escapesTextAndLinksBackToTheApp() {
        Notification n = new Notification(null, NotificationType.DEADLINE, "k", "Last date <b>soon</b>",
                "Apply & track", "/applications", Instant.EPOCH);
        EmailTemplates.Email email = templates.render(n, "Priya <script> Sharma");
        assertThat(email.subject()).isEqualTo("Last date <b>soon</b>");
        assertThat(email.html()).contains("Last date &lt;b&gt;soon&lt;/b&gt;", "Apply &amp; track",
                "Hi Priya,", "https://scholarmate.example/applications", "https://scholarmate.example/settings");
        assertThat(email.html()).doesNotContain("<b>soon", "<script>");
        assertThat(email.text()).contains("Hi Priya,", "https://scholarmate.example/applications");
    }
}
