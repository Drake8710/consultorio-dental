package mx.sonrisa.delivery;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailDeliveryStrategy implements DeliveryStrategy {
    private final ObjectProvider<JavaMailSender> mailProvider;
    private final String from;

    public EmailDeliveryStrategy(ObjectProvider<JavaMailSender> mailProvider,
            @Value("${app.reminders.mail-from:}") String from) {
        this.mailProvider = mailProvider;
        this.from = from;
    }

    @Override public DeliveryChannel channel() { return DeliveryChannel.EMAIL; }
    @Override public boolean isConfigured() { return mailProvider.getIfAvailable() != null && !from.isBlank(); }

    @Override
    public void deliver(OutboundMessage message) {
        JavaMailSender mail = mailProvider.getIfAvailable();
        if (mail == null || from.isBlank()) throw new IllegalStateException("Configura SMTP y APP_REMINDER_MAIL_FROM");
        if (message.recipient() == null || message.recipient().isBlank()) throw new IllegalArgumentException("El paciente no tiene correo registrado");
        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom(from);
        email.setTo(message.recipient());
        email.setSubject(message.subject());
        email.setText(message.body());
        mail.send(email);
    }
}
