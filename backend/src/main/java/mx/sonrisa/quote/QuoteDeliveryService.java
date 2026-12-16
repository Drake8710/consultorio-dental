package mx.sonrisa.quote;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import java.util.List;
import java.util.Map;

@Service
public class QuoteDeliveryService {
    public enum Channel { EMAIL, WHATSAPP }
    private final JdbcTemplate db;private final QuoteService quotes;private final ObjectProvider<JavaMailSender> mailProvider;private final RestClient http=RestClient.create();
    private final String mailFrom,waToken,waPhoneId,waTemplate,waLanguage,waVersion;
    public QuoteDeliveryService(JdbcTemplate db,QuoteService quotes,ObjectProvider<JavaMailSender> mailProvider,
      @Value("${app.reminders.mail-from:}")String mailFrom,@Value("${app.reminders.whatsapp-token:}")String waToken,
      @Value("${app.reminders.whatsapp-phone-id:}")String waPhoneId,@Value("${app.reminders.quote-template:quote_ready}")String waTemplate,
      @Value("${app.reminders.whatsapp-language:es_MX}")String waLanguage,@Value("${app.reminders.whatsapp-api-version:v22.0}")String waVersion){this.db=db;this.quotes=quotes;this.mailProvider=mailProvider;this.mailFrom=mailFrom;this.waToken=waToken;this.waPhoneId=waPhoneId;this.waTemplate=waTemplate;this.waLanguage=waLanguage;this.waVersion=waVersion;}
    @Transactional public QuoteService.Quote send(long id,Channel channel){var q=quotes.get(id);var patient=db.queryForMap("SELECT email,phone FROM patient WHERE id=?",q.patientId());String text="Presupuesto "+q.id()+" para "+q.patientName()+"\n\n"+q.items().stream().map(i->i.description()+" × "+i.quantity()+" — $"+i.total()).reduce((a,b)->a+"\n"+b).orElse("Sin conceptos")+"\n\nTotal: $"+q.total()+" MXN\nVálido hasta: "+(q.validUntil()==null?"sin fecha":q.validUntil())+"\n\nConsultorio dental";
        if(channel==Channel.EMAIL){JavaMailSender mail=mailProvider.getIfAvailable();if(mail==null||mailFrom.isBlank())throw new IllegalStateException("Configura SMTP y APP_REMINDER_MAIL_FROM");String email=(String)patient.get("email");if(email==null||email.isBlank())throw new IllegalArgumentException("El paciente no tiene correo registrado");SimpleMailMessage message=new SimpleMailMessage();message.setFrom(mailFrom);message.setTo(email);message.setSubject("Tu presupuesto dental · Consultorio");message.setText(text);mail.send(message);}
        else {if(waToken.isBlank()||waPhoneId.isBlank())throw new IllegalStateException("Configura la API de WhatsApp Business");String phone=(String)patient.get("phone");if(phone==null||phone.isBlank())throw new IllegalArgumentException("El paciente no tiene teléfono registrado");http.post().uri("https://graph.facebook.com/"+waVersion+"/"+waPhoneId+"/messages").header("Authorization","Bearer "+waToken).body(Map.of("messaging_product","whatsapp","to",phone.replaceAll("[^0-9]",""),"type","template","template",Map.of("name",waTemplate,"language",Map.of("code",waLanguage),"components",List.of(Map.of("type","body","parameters",List.of(Map.of("type","text","text",q.patientName()),Map.of("type","text","text",q.total().toPlainString()),Map.of("type","text","text",q.validUntil()==null?"sin fecha":q.validUntil().toString()))))))).retrieve().toBodilessEntity();}
        return quotes.status(id,"SENT");
    }
}
