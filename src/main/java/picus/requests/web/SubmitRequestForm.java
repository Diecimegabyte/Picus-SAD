package picus.requests.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import picus.requests.domain.RecipientType;

/** Campi ammessi per l'invio; non esiste un campo organizationId. */
public record SubmitRequestForm(@NotNull UUID measureId, @NotNull RecipientType recipientType,
        @NotBlank @Size(max = 1000) String note) { }
