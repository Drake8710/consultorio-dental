package mx.sonrisa.reminder;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
public class ReminderService {
    private record Reminder(long id,long appointmentId,String channel,String email,String phone,String patient,OffsetDateTime startsAt,String service){}
    private final JdbcTemplate db; private final ObjectProvider<JavaMailSender> mailProvider; private final RestClient http=RestClient.create();
    private final String mailFrom,waToken,waPhoneId,waTemplate,waLanguage,waVersion;
    public ReminderService(JdbcTemplate db,ObjectProvider<JavaMailSender> mailProvider,
        @Value("${app.reminders.mail-from:}")String mailFrom,@Value("${app.reminders.whatsapp-token:}")String waToken,
        @Value("${app.reminders.whatsapp-phone-id:}")String waPhoneId,@Value("${app.reminders.whatsapp-template:appointment_reminder}")String waTemplate,
        @Value("${app.reminders.whatsapp-language:es_MX}")String waLanguage,@Value("${app.reminders.whatsapp-api-version:v22.0}")String waVersion){this.db=db;this.mailProvider=mailProvider;this.mailFrom=mailFrom;this.waToken=waToken;this.waPhoneId=waPhoneId;this.waTemplate=waTemplate;this.waLanguage=waLanguage;this.waVersion=waVersion;}
    @Scheduled(cron="0 */5 * * * *") public void dispatchDue(){List<Reminder> due=db.query("SELECT r.id,r.appointment_id,r.channel,p.email,p.phone,concat(p.first_name,' ',p.last_name) patient,a.starts_at,s.name service FROM appointment_reminder r JOIN appointment a ON a.id=r.appointment_id JOIN patient p ON p.id=a.patient_id LEFT JOIN service s ON s.id=a.service_id WHERE r.status='PENDING' AND r.scheduled_at<=now() AND a.status<>'CANCELLED' ORDER BY r.scheduled_at LIMIT 50",(rs,n)->new Reminder(rs.getLong("id"),rs.getLong("appointment_id"),rs.getString("channel"),rs.getString("email"),rs.getString("phone"),rs.getString("patient"),rs.getObject("starts_at",OffsetDateTime.class),rs.getString("service")));
        for(Reminder r:due){if("EMAIL".equals(r.channel())&&(mailProvider.getIfAvailable()==null||mailFrom.isBlank()))continue;if("WHATSAPP".equals(r.channel())&&(waToken.isBlank()||waPhoneId.isBlank()))continue;try{if("EMAIL".equals(r.channel()))sendEmail(r);else if("WHATSAPP".equals(r.channel()))sendWhatsApp(r);else throw new IllegalArgumentException("Canal de recordatorio desconocido");db.update("UPDATE appointment_reminder SET status='SENT',sent_at=now(),last_error=NULL WHERE id=?",r.id());}catch(Exception ex){db.update("UPDATE appointment_reminder SET status='FAILED',last_error=? WHERE id=?",shortError(ex),r.id());}}
    }
    private void sendEmail(Reminder r){JavaMailSender mail=mailProvider.getIfAvailable();if(mail==null||mailFrom.isBlank())throw new IllegalStateException("Configura SMTP y APP_REMINDER_MAIL_FROM");if(r.email()==null||r.email().isBlank())throw new IllegalStateException("El paciente no tiene correo registrado");SimpleMailMessage m=new SimpleMailMessage();m.setFrom(mailFrom);m.setTo(r.email());m.setSubject("Recordatorio de tu cita dental");m.setText("Hola "+r.patient()+", te recordamos tu cita el "+r.startsAt()+""+(r.service()==null?"":" para "+r.service())+". Si necesitas cambiarla, contacta al consultorio.");mail.send(m);}
    private void sendWhatsApp(Reminder r){if(waToken.isBlank()||waPhoneId.isBlank())throw new IllegalStateException("Configura la API de WhatsApp Business");if(r.phone()==null||r.phone().isBlank())throw new IllegalStateException("El paciente no tiene teléfono registrado");http.post().uri("https://graph.facebook.com/"+waVersion+"/"+waPhoneId+"/messages").header("Authorization","Bearer "+waToken).body(Map.of("messaging_product","whatsapp","to",r.phone().replaceAll("[^0-9]",""),"type","template","template",Map.of("name",waTemplate,"language",Map.of("code",waLanguage),"components",List.of(Map.of("type","body","parameters",List.of(Map.of("type","text","text",r.patient()),Map.of("type","text","text",r.startsAt().toString()),Map.of("type","text","text",r.service()==null?"tu cita":r.service()))))))).retrieve().toBodilessEntity();}
    private String shortError(Exception e){String s=e.getMessage()==null?e.getClass().getSimpleName():e.getMessage();return s.substring(0,Math.min(s.length(),900));}
}
