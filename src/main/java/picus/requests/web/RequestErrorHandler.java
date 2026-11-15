package picus.requests.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import picus.requests.application.RequestNotFoundException;
import picus.requests.domain.InvalidTransitionException;

/** Risposte senza dati della pratica, identiche per identificativo assente o di altra OPT. */
@ControllerAdvice(basePackages = "picus.requests.web")
public class RequestErrorHandler {
    @ExceptionHandler(RequestNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    String notFound() { return "Richiesta non trovata."; }

    @ExceptionHandler({InvalidTransitionException.class, ObjectOptimisticLockingFailureException.class, PessimisticLockingFailureException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    @ResponseBody
    String conflict() { return "Operazione non consentita nello stato corrente. Aggiornare la pagina."; }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ResponseBody
    String invalid() { return "Dati non validi. Non inserire dati personali dell'assistito."; }
}
