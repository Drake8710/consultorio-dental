package mx.sonrisa.quote;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record QuoteRequest(@NotNull Long patientId, LocalDate validUntil, String notes,
    @PositiveOrZero BigDecimal discount, @Valid List<Item> items) {
    public record Item(Long serviceId,@Positive BigDecimal quantity,@PositiveOrZero BigDecimal unitPrice,String description) {}
}
