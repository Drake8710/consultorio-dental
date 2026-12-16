package mx.sonrisa.service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

public record ServiceRequest(@NotBlank String name, String code, String category, String description, @PositiveOrZero java.math.BigDecimal price,
        @PositiveOrZero java.math.BigDecimal cost, Integer durationMinutes, Boolean active) {}
