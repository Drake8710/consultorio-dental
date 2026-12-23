package mx.sonrisa.patient;

import java.time.LocalDate;

public record Patient(long id, String firstName, String lastName, LocalDate birthDate, String bloodType,
        String sex, String phone, String email, String address, String emergencyContact, boolean active) {}
