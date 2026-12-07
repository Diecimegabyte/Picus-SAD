package picus.requests.application;

/**
 * Azioni che il Banco può compiere su una richiesta, calcolate dal caso d'uso con le regole del dominio
 * e della coda FIFO. Il template le legge e non confronta lo stato. {@code canScheduleAppointment}: richiesta
 * accettata dal Centro PICUS ancora senza appuntamento, che il Banco fissa al suo posto (US-36).
 */
public record BancoActions(boolean canTakeCharge, boolean waitingInQueue, boolean inProgress,
        boolean canPropose, boolean canResolveProposal, boolean bancoRecordsAnswer, boolean canReject,
        boolean canScheduleAppointment) { }
