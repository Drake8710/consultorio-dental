package mx.sonrisa.delivery;

import java.util.List;

public record OutboundMessage(String recipient, String subject, String body,
        String templateName, String language, List<String> templateParameters) {
    public OutboundMessage {
        templateParameters = templateParameters == null ? List.of() : List.copyOf(templateParameters);
    }
}
