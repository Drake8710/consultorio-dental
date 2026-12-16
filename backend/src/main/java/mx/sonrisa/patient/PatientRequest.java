package mx.sonrisa.patient;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record PatientRequest(@NotBlank String firstName, @NotBlank String lastName, LocalDate birthDate,
        String bloodType, String sex, String phone, @Email String email, String address,
        String emergencyContact, Boolean active) {}
