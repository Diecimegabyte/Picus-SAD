package picus.requests.application;

import java.util.List;
import picus.requests.domain.RequestStatus;

/** Una pagina delle pratiche chiuse del Banco con lo stesso stato, dalla più recente. */
public record BancoClosedPage(RequestStatus status, List<BancoRequestRow> rows, int page, boolean hasNext) {
    public BancoClosedPage {
        rows = List.copyOf(rows);
    }
}
