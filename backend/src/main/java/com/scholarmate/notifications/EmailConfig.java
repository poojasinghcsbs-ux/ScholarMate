package com.scholarmate.notifications;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class EmailConfig {

    @Bean
    public EmailSender emailSender(RestClient.Builder builder,
                                   @Value("${app.email.resend-api-key:}") String apiKey,
                                   @Value("${app.email.from:}") String from) {
        if (apiKey.isBlank()) {
            return new LoggingEmailSender();
        }
        if (from.isBlank()) {
            throw new IllegalStateException("RESEND_API_KEY is set but EMAIL_FROM is not, e.g. "
                    + "\"ScholarMate <alerts@your-domain>\" on a domain verified in Resend.");
        }
        return new ResendEmailSender(builder, apiKey, from);
    }
}
