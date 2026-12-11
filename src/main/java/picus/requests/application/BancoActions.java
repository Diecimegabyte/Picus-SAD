package picus.requests.application;

/**
 * Azioni che il Banco può compiere su una richiesta, calcolate dal caso d'uso con le regole del dominio
 * e della coda FIFO. Il template le legge e non confronta lo stato. {@code canScheduleAppointment}: richiesta
 * accettata ancora senza appuntamento (o dopo «Non svolto»): lo fissa il Banco, per qualunque erogatore (US-42, US-41).
 * {@code canRecordCentroOutcome}: per il Centro PICUS, dopo l'orario dell'appuntamento, il Banco ne registra l'esito.
 */
public record BancoActions(
        boolean canTakeCharge,
        boolean waitingInQueue,
        boolean inProgress,
        boolean canPropose,
        boolean canResolveProposal,
        boolean bancoRecordsAnswer,
        boolean canReject,
        boolean canScheduleAppointment,
        boolean canRecordCentroOutcome,
        boolean waitingCentroAppointmentTime) { }
