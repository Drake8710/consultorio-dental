package mx.sonrisa.quote;

import mx.sonrisa.delivery.DeliveryChannel;
import mx.sonrisa.delivery.DeliveryDispatcher;
import mx.sonrisa.delivery.OutboundMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
public class QuoteDeliveryService {
    public enum Channel { EMAIL, WHATSAPP }

    private final JdbcTemplate db;
    private final QuoteService quotes;
    private final DeliveryDispatcher delivery;
    private final String whatsappTemplate;
    private final String language;

    public QuoteDeliveryService(JdbcTemplate db, QuoteService quotes, DeliveryDispatcher delivery,
            @Value("${app.reminders.quote-template:quote_ready}") String whatsappTemplate,
            @Value("${app.reminders.whatsapp-language:es_MX}") String language) {
        this.db = db;
        this.quotes = quotes;
        this.delivery = delivery;
        this.whatsappTemplate = whatsappTemplate;
        this.language = language;
    }

    @Transactional
    public QuoteService.Quote send(long id, Channel channel) {
        var quote = quotes.get(id);
        LocalDate today = LocalDate.now(ZoneId.of("America/Mexico_City"));
        if (quote.validUntil() != null && quote.validUntil().isBefore(today)) {
            quotes.expireOverdue(today);
            return quotes.get(id);
        }
        if (!"DRAFT".equals(quote.status())) {
            throw new IllegalArgumentException("Solo se puede enviar un presupuesto en borrador");
        }
        var patient = db.queryForMap("SELECT email,phone FROM patient WHERE id=?", quote.patientId());
        String text = "Presupuesto " + quote.id() + " para " + quote.patientName() + "\n\n"
                + quote.items().stream().map(item -> item.description() + " × " + item.quantity() + " — $" + item.total())
                        .reduce((left, right) -> left + "\n" + right).orElse("Sin conceptos")
                + "\n\nTotal: $" + quote.total() + " MXN\nVálido hasta: "
                + (quote.validUntil() == null ? "sin fecha" : quote.validUntil()) + "\n\nConsultorio dental";

        DeliveryChannel deliveryChannel = DeliveryChannel.valueOf(channel.name());
        String recipient = (String) patient.get(channel == Channel.EMAIL ? "email" : "phone");
        OutboundMessage message = new OutboundMessage(recipient, "Tu presupuesto dental · Consultorio", text,
                whatsappTemplate, language, List.of(quote.patientName(), quote.total().toPlainString(),
                        quote.validUntil() == null ? "sin fecha" : quote.validUntil().toString()));
        delivery.deliver(deliveryChannel, message);
        return quotes.status(id, "SENT");
    }
}
