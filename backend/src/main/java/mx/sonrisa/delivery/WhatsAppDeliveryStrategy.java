package mx.sonrisa.delivery;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class WhatsAppDeliveryStrategy implements DeliveryStrategy {
    private final RestClient http = RestClient.create();
    private final String token;
    private final String phoneId;
    private final String apiVersion;

    public WhatsAppDeliveryStrategy(@Value("${app.reminders.whatsapp-token:}") String token,
            @Value("${app.reminders.whatsapp-phone-id:}") String phoneId,
            @Value("${app.reminders.whatsapp-api-version:v22.0}") String apiVersion) {
        this.token = token;
        this.phoneId = phoneId;
        this.apiVersion = apiVersion;
    }

    @Override public DeliveryChannel channel() { return DeliveryChannel.WHATSAPP; }
    @Override public boolean isConfigured() { return !token.isBlank() && !phoneId.isBlank(); }

    @Override
    public void deliver(OutboundMessage message) {
        if (!isConfigured()) throw new IllegalStateException("Configura la API de WhatsApp Business");
        if (message.recipient() == null || message.recipient().isBlank()) throw new IllegalArgumentException("El paciente no tiene teléfono registrado");
        List<Map<String, Object>> parameters = message.templateParameters().stream()
                .map(value -> Map.<String, Object>of("type", "text", "text", value)).toList();
        http.post()
                .uri("https://graph.facebook.com/" + apiVersion + "/" + phoneId + "/messages")
                .header("Authorization", "Bearer " + token)
                .body(Map.of("messaging_product", "whatsapp", "to", message.recipient().replaceAll("[^0-9]", ""),
                        "type", "template", "template", Map.of("name", message.templateName(),
                                "language", Map.of("code", message.language()),
                                "components", List.of(Map.of("type", "body", "parameters", parameters)))))
                .retrieve().toBodilessEntity();
    }
}
