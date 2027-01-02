package mx.sonrisa.quote;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

@Component
public class QuoteExpirationTask {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Mexico_City");

    private final QuoteService quotes;

    public QuoteExpirationTask(QuoteService quotes) {
        this.quotes = quotes;
    }

    @Scheduled(fixedRate = 86_400_000L)
    public void expireOverdueQuotes() {
        quotes.expireOverdue(LocalDate.now(BUSINESS_ZONE));
    }
}
