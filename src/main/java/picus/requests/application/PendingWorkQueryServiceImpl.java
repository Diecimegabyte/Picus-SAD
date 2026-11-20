package picus.requests.application;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.requests.api.PendingWork;
import picus.requests.api.PendingWorkQueryService;

/** Conteggi del menu: ogni ruolo vede solo il lavoro che gli compete. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class PendingWorkQueryServiceImpl implements PendingWorkQueryService {
    private final IdentityQueryService identity;
    private final RequestService requests;
    private final OutcomeNotificationService notifications;

    @Override
    // shortcut: il Banco legge tutta la coda a ogni pagina per contare le Inviate; passare a una query di conteggio se la coda cresce.
    public PendingWork forCurrentUser() {
        CurrentUser user = identity.currentUser();
        return switch (user.role()) {
            case OPERATORE_BANCO -> new PendingWork(requests.listGroupedForBanco().submitted().size(), 0, 0);
            // Un OPT senza organizzazione non ha lavoro da contare: il menu non deve far fallire la pagina.
            case OPERATORE_OPT -> user.organizationId() == null ? PendingWork.none() : new PendingWork(0, requests.listPendingProposalsForCandidate().size(),
                notifications.unseenCountForOpt());
            case OPERATORE_PAGATO_DAL_BANCO -> new PendingWork(0, requests.listPendingProposalsForCandidate().size(), 0);
            case AMMINISTRATORE_ACCOUNT -> PendingWork.none();
        };
    }
}
