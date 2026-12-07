package picus.requests.application;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.requests.domain.OutcomeNotificationRepository;

/** Consultazione e stato personale delle notifiche, filtrati per l'OPT autenticata. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OutcomeNotificationService {
    private static final Logger LOG = LoggerFactory.getLogger(OutcomeNotificationService.class);
    private final OutcomeNotificationRepository notifications;
    private final IdentityQueryService identity;

    public List<OutcomeNotificationView> listForOpt() {
        CurrentUser user = currentOpt();
        return notifications.findByOrganizationId(user.organizationId()).stream()
            .map(n -> new OutcomeNotificationView(n.getRequestId(), n.getOutcome(), n.getCreatedAt(),
                n.getRejectionReason(), n.isUnseenBy(user.userId()), n.getRequestNumber()))
            .sorted(Comparator.comparing(OutcomeNotificationView::unseen).reversed()
                .thenComparing(OutcomeNotificationView::createdAt, Comparator.reverseOrder())
                .thenComparing(OutcomeNotificationView::requestId))
            .toList();
    }

    public long unseenCountForOpt() {
        CurrentUser user = currentOpt();
        return notifications.countUnseen(user.organizationId(), user.userId());
    }

    /** Idempotente anche fra transazioni: la notifica resta bloccata fino alla fine (come per gli appuntamenti). */
    @Transactional
    public void markSeen(UUID requestId) {
        CurrentUser user = currentOpt();
        var notification = notifications.findLockedByRequestIdAndOrganizationId(requestId, user.organizationId())
            .orElseThrow(() -> {
                LOG.info("Notifica assente o accesso negato: userId={}, requestId={}", user.userId(), requestId);
                return new RequestNotFoundException();
            });
        notification.markSeenBy(user.userId());
        notifications.save(notification);
    }

    /**
     * Segna come viste tutte le notifiche della propria organizzazione per l'utente corrente (#149).
     * Come {@link #markSeen(UUID)}, ognuno vede le notifiche della sola OPT di appartenenza e le righe restano
     * bloccate fino alla fine. Dalla pagina si chiama attraverso {@link OptNotificationsService#markAllSeen()}.
     *
     * @return quante notifiche erano nuove
     */
    @Transactional
    public int markAllSeen() {
        CurrentUser user = currentOpt();
        int changed = 0;
        for (var notification : notifications.findLockedByOrganizationId(user.organizationId())) {
            if (notification.isUnseenBy(user.userId())) {
                notification.markSeenBy(user.userId());
                notifications.save(notification);
                changed++;
            }
        }
        return changed;
    }

    private CurrentUser currentOpt() {
        CurrentUser user = identity.currentUser();
        if (user.role() != UserRole.OPERATORE_OPT || user.organizationId() == null) {
            LOG.warn("Accesso alle notifiche negato: userId={}", user.userId());
            throw new AccessDeniedException("Accesso non consentito.");
        }
        return user;
    }
}
