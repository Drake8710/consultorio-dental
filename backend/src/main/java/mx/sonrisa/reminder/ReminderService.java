package mx.sonrisa.reminder;

import mx.sonrisa.delivery.DeliveryChannel;
import mx.sonrisa.delivery.DeliveryDispatcher;
import mx.sonrisa.delivery.OutboundMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class ReminderService {
    private record Reminder(long id, String channel, String email, String phone, String patient,
            OffsetDateTime startsAt, String service) {}

    private final JdbcTemplate db;
    private final DeliveryDispatcher delivery;
    private final String whatsappTemplate;
    private final String language;

    public ReminderService(JdbcTemplate db, DeliveryDispatcher delivery,
            @Value("${app.reminders.whatsapp-template:appointment_reminder}") String whatsappTemplate,
            @Value("${app.reminders.whatsapp-language:es_MX}") String language) {
        this.db = db;
        this.delivery = delivery;
        this.whatsappTemplate = whatsappTemplate;
        this.language = language;
    }

    @Scheduled(cron = "0 */5 * * * *")
    public void dispatchDue() {
        List<Reminder> due = db.query("SELECT r.id,r.channel,p.email,p.phone,concat(p.first_name,' ',p.last_name) patient,"
                        + "a.starts_at,s.name service FROM appointment_reminder r JOIN appointment a ON a.id=r.appointment_id "
                        + "JOIN patient p ON p.id=a.patient_id LEFT JOIN service s ON s.id=a.service_id "
                        + "WHERE r.status='PENDING' AND r.scheduled_at<=now() AND a.status<>'CANCELLED' "
                        + "ORDER BY r.scheduled_at LIMIT 50",
                (rs, row) -> new Reminder(rs.getLong("id"), rs.getString("channel"), rs.getString("email"),
                        rs.getString("phone"), rs.getString("patient"), rs.getObject("starts_at", OffsetDateTime.class),
                        rs.getString("service")));

        for (Reminder reminder : due) {
            try {
                DeliveryChannel channel = DeliveryChannel.valueOf(reminder.channel());
                if (!delivery.isConfigured(channel)) continue;
                String text = "Hola " + reminder.patient() + ", te recordamos tu cita el " + reminder.startsAt()
                        + (reminder.service() == null ? "" : " para " + reminder.service())
                        + ". Si necesitas cambiarla, contacta al consultorio.";
                OutboundMessage message = new OutboundMessage(
                        channel == DeliveryChannel.EMAIL ? reminder.email() : reminder.phone(),
                        "Recordatorio de tu cita dental", text, whatsappTemplate, language,
                        List.of(reminder.patient(), reminder.startsAt().toString(),
                                reminder.service() == null ? "tu cita" : reminder.service()));
                delivery.deliver(channel, message);
                db.update("UPDATE appointment_reminder SET status='SENT',sent_at=now(),last_error=NULL WHERE id=?", reminder.id());
            } catch (Exception ex) {
                db.update("UPDATE appointment_reminder SET status='FAILED',last_error=? WHERE id=?", shortError(ex), reminder.id());
            }
        }
    }

    private String shortError(Exception ex) {
        String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
        return message.substring(0, Math.min(message.length(), 900));
    }
}
