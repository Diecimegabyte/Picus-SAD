package picus.requests.application;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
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
import picus.providers.api.ProviderQueryService;
import picus.requests.domain.AppointmentNotification;
import picus.requests.domain.AppointmentNotification.Audience;
import picus.requests.domain.AppointmentMode;
import picus.requests.domain.AppointmentNotificationRepository;
import picus.requests.domain.ServiceRequest;

/**
 * Notifiche interne dell'appuntamento fissato dal Banco (US-42, criterio 6). L'OPT le legge con gli esiti, l'operatore
 * nella sua pagina delle notifiche. Ognuno vede solo le proprie: la sua OPT oppure il suo account.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppointmentNotificationService {
    private static final Logger LOG = LoggerFactory.getLogger(AppointmentNotificationService.class);
    private final AppointmentNotificationRepository notifications;
    private final ProviderQueryService providers;
    private final IdentityQueryService identity;

    /**
     * Notifica l'OPT richiedente e l'erogatore: la sua OPT, oppure il suo account di operatore se è ancora attivo. Il
     * Centro PICUS non ha account. Un operatore revocato o anonimizzato resta nella pratica ma non riceve più
     * notifiche personali (#175): l'anonimizzazione le ha cancellate e non devono ricomparire. L'account resta
     * bloccato fino alla fine della transazione del Banco, così una revoca in corso o aspetta questa notifica (e la
     * pulizia successiva la trova) o è già chiusa e la notifica non si crea.
     */
    void notifyScheduled(ServiceRequest request, Instant now) {
        notifications.save(AppointmentNotification.forRequester(request, now));
        request.acceptedProviderId().flatMap(providers::findById).ifPresent(provider -> {
            if (provider.organizationId() != null) {
                notifications.save(AppointmentNotification.forProvider(request, provider.organizationId(), null, now));
            } else if (identity.lockIfActive(provider.accountUserId())) {
                notifications.save(AppointmentNotification.forProvider(request, null, provider.accountUserId(), now));
            }
        });
    }

    /** Notifica lo spostamento a richiedente ed erogatore, copiando la data vecchia e quella nuova. */
    void notifyMoved(ServiceRequest request, Instant oldStartsAt, Instant now) {
        notifications.save(AppointmentNotification.forRequesterMove(request, oldStartsAt, now));
        request.acceptedProviderId().flatMap(providers::findById).ifPresent(provider ->
            notifyProviderMove(request, provider, oldStartsAt, now));
    }

    private void notifyProviderMove(ServiceRequest request, picus.providers.api.ProviderView provider,
                                    Instant oldStartsAt, Instant now) {
        if (provider.organizationId() != null) {
            notifications.save(AppointmentNotification.forProviderMove(request, provider.organizationId(), null,
                oldStartsAt, now));
        } else if (identity.lockIfActive(provider.accountUserId())) {
            notifications.save(AppointmentNotification.forProviderMove(request, null, provider.accountUserId(),
                oldStartsAt, now));
        }
    }

    /** Notifica l'annullamento a richiedente ed erogatore. */
    void notifyCancelled(ServiceRequest request, Instant oldStartsAt, AppointmentMode oldMode, String reason, Instant now) {
        notifications.save(AppointmentNotification.forRequesterCancellation(request, oldStartsAt, oldMode, reason, now));
        request.acceptedProviderId().flatMap(providers::findById).ifPresent(provider -> {
            if (provider.organizationId() != null) {
                notifications.save(AppointmentNotification.forProviderCancellation(request, provider.organizationId(), null,
                    oldStartsAt, oldMode, reason, now));
            } else if (identity.lockIfActive(provider.accountUserId())) {
                notifications.save(AppointmentNotification.forProviderCancellation(request, null, provider.accountUserId(),
                    oldStartsAt, oldMode, reason, now));
            }
        });
    }

    /** Le notifiche dell'utente: prima le nuove, poi dalla più recente. */
    public List<AppointmentNotificationView> listForCurrentUser() {
        CurrentUser user = recipient();
        List<AppointmentNotification> found = user.role() == UserRole.OPERATORE_OPT
            ? notifications.findByOrganizationId(user.organizationId())
            : notifications.findByAccountId(user.userId());
        return found.stream().map(n -> view(n, user))
            .sorted(Comparator.comparing(AppointmentNotificationView::unseen).reversed()
                .thenComparing(AppointmentNotificationView::createdAt, Comparator.reverseOrder())
                .thenComparing(AppointmentNotificationView::id))
            .toList();
    }

    /** Contatore del menu. */
    public long unseenCountForCurrentUser() {
        CurrentUser user = recipient();
        return user.role() == UserRole.OPERATORE_OPT
            ? notifications.countUnseenByOrganization(user.organizationId(), user.userId())
            : notifications.countUnseenByAccount(user.userId(), user.userId());
    }

    /**
     * Idempotente anche fra transazioni: la riga della notifica resta bloccata fino alla fine, così un secondo invio
     * contemporaneo dello stesso utente aspetta e trova la consultazione già salvata.
     */
    @Transactional
    public void markSeen(UUID id) {
        CurrentUser user = recipient();
        Optional<AppointmentNotification> found = user.role() == UserRole.OPERATORE_OPT
            ? notifications.findLockedByIdAndOrganizationId(id, user.organizationId())
            : notifications.findLockedByIdAndAccountId(id, user.userId());
        AppointmentNotification notification = found.orElseThrow(() -> {
            LOG.info("Notifica dell'appuntamento assente o accesso negato: userId={}, id={}", user.userId(), id);
            return new RequestNotFoundException();
        });
        notification.markSeenBy(user.userId());
        notifications.save(notification);
    }

    /** Blocca le notifiche dell'utente come {@link #markSeen}. @return quante notifiche erano nuove */
    @Transactional
    public int markAllSeen() {
        CurrentUser user = recipient();
        List<AppointmentNotification> found = user.role() == UserRole.OPERATORE_OPT
            ? notifications.findLockedByOrganizationId(user.organizationId())
            : notifications.findLockedByAccountId(user.userId());
        int changed = 0;
        for (var notification : found) {
            if (notification.isUnseenBy(user.userId())) {
                notification.markSeenBy(user.userId());
                notifications.save(notification);
                changed++;
            }
        }
        return changed;
    }

    private static AppointmentNotificationView view(AppointmentNotification n, CurrentUser user) {
        String base = user.role() == UserRole.OPERATORE_OPT ? "/opt" : "/operatore";
        String path = n.getAudience() == Audience.RICHIEDENTE
            ? "/opt/requests/" + n.getRequestId() : base + "/assigned/" + n.getRequestId();
        return new AppointmentNotificationView(n.getId(), n.getRequestId(), RequestReference.format(n.getRequestNumber()),
            n.getStartsAt(), n.getMode(), path, n.getCreatedAt(), n.isUnseenBy(user.userId()),
            n.getKind(), n.getOldStartsAt(), n.getReason());
    }

    /** OPT con organizzazione oppure Operatore pagato dal Banco. */
    private CurrentUser recipient() {
        CurrentUser user = identity.currentUser();
        boolean opt = user.role() == UserRole.OPERATORE_OPT && user.organizationId() != null;
        if (!opt && user.role() != UserRole.OPERATORE_PAGATO_DAL_BANCO) {
            LOG.warn("Accesso alle notifiche degli appuntamenti negato: userId={}", user.userId());
            throw new AccessDeniedException("Accesso non consentito.");
        }
        return user;
    }
}
