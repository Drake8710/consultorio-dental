package mx.sonrisa.appointment;

import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;

public record AppointmentRequest(@NotNull Long patientId, Long providerId, Long serviceId,
    @NotNull OffsetDateTime startsAt, @NotNull OffsetDateTime endsAt, String status, String reason,
    boolean emailReminder, boolean whatsappReminder) {}
