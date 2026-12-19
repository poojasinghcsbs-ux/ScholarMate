package com.scholarmate.notifications;

import com.scholarmate.dto.NotificationResponse;
import com.scholarmate.dto.NotificationSettings;
import com.scholarmate.entity.Notification;
import com.scholarmate.entity.NotificationType;
import com.scholarmate.entity.User;
import com.scholarmate.exception.ResourceNotFoundException;
import com.scholarmate.repository.NotificationRepository;
import com.scholarmate.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Creates notifications (once per event) and emails them when the student wants that. */
@Service
public class NotificationService {

    public static final int LIST_LIMIT = 50;
    /** Unsent emails are retried for this long, then left: an old reminder isn't worth sending. */
    static final Duration EMAIL_RETRY_WINDOW = Duration.ofDays(2);

    private final NotificationRepository repository;
    private final UserRepository users;
    private final EmailSender email;
    private final EmailTemplates templates;
    private final Clock clock;
    /** Emailing runs in a transaction of its own: it is called after another one has committed. */
    private final TransactionTemplate newTransaction;

    public NotificationService(NotificationRepository repository, UserRepository users, EmailSender email,
                               EmailTemplates templates, Clock clock, PlatformTransactionManager transactions) {
        this.repository = repository;
        this.users = users;
        this.email = email;
        this.templates = templates;
        this.clock = clock;
        this.newTransaction = new TransactionTemplate(transactions);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * Creates the notification unless this user already has one with the same key. If created,
     * it is emailed once the surrounding transaction commits.
     *
     * @return the new notification, or empty if it already existed
     */
    @Transactional
    public Optional<Notification> notify(User user, NotificationType type, String dedupeKey, String title,
                                         String body, String link) {
        if (repository.existsByUserIdAndDedupeKey(user.getId(), dedupeKey)) {
            return Optional.empty();
        }
        Notification saved = repository.save(new Notification(user, type, dedupeKey, title, body, link, clock.instant()));
        Long id = saved.getId();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    emailById(id);
                }
            });
        } else {
            emailById(id);
        }
        return Optional.of(saved);
    }

    /**
     * Emails recent notifications created before {@code before} that couldn't be sent then, so a
     * failure is retried by the next run, not straight away. Returns how many went out.
     */
    public int retryUnsentEmails(Instant before) {
        if (!email.isEnabled()) {
            return 0;
        }
        int sent = 0;
        for (Notification n : repository.findByEmailedAtIsNullAndCreatedAtAfter(clock.instant().minus(EMAIL_RETRY_WINDOW))) {
            if (n.getCreatedAt().isBefore(before) && emailById(n.getId())) {
                sent++;
            }
        }
        return sent;
    }

    /** Sends one notification by email if the user wants it. */
    boolean emailById(Long id) {
        return Boolean.TRUE.equals(newTransaction.execute(status -> {
            Notification n = repository.findById(id).orElse(null);
            if (n == null || n.getEmailedAt() != null || !n.getUser().wantsEmail(n.getType())) {
                return false;
            }
            EmailTemplates.Email message = templates.render(n, n.getUser().getFullName());
            if (!email.send(n.getUser().getEmail(), message.subject(), message.html(), message.text())) {
                return false;
            }
            n.markEmailed(clock.instant());
            return true;
        }));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listForEmail(String email) {
        return repository.findByUserIdOrderByCreatedAtDescIdDesc(user(email).getId(), PageRequest.of(0, LIST_LIMIT))
                .stream().map(NotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCountForEmail(String email) {
        return repository.countByUserIdAndReadAtIsNull(user(email).getId());
    }

    @Transactional
    public NotificationResponse markReadForEmail(Long id, String email) {
        Notification n = repository.findByIdAndUserId(id, user(email).getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        n.markRead(clock.instant());
        return NotificationResponse.from(n);
    }

    @Transactional
    public void markAllReadForEmail(String email) {
        repository.markAllRead(user(email).getId(), clock.instant());
    }

    @Transactional(readOnly = true)
    public NotificationSettings settingsForEmail(String email) {
        return settingsOf(user(email));
    }

    @Transactional
    public NotificationSettings updateSettingsForEmail(NotificationSettings request, String email) {
        User user = user(email);
        user.setEmailDeadlineReminders(request.emailDeadlineReminders());
        user.setEmailNewMatches(request.emailNewMatches());
        user.setEmailRenewalReminders(request.emailRenewalReminders());
        user.setEmailStatusUpdates(request.emailStatusUpdates());
        return settingsOf(users.save(user));
    }

    private NotificationSettings settingsOf(User u) {
        return new NotificationSettings(u.isEmailDeadlineReminders(), u.isEmailNewMatches(),
                u.isEmailRenewalReminders(), u.isEmailStatusUpdates(), email.isEnabled());
    }

    private User user(String email) {
        return users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("Account not found."));
    }
}
