package mx.sonrisa.clinical;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record TreatmentRequest(Long serviceId,@NotBlank String status,String notes,LocalDate startedOn,LocalDate completedOn) {}
