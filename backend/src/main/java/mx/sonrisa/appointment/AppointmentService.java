package mx.sonrisa.appointment;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class AppointmentService {
    public record Appointment(long id,long patientId,String patientName,Long providerId,Long serviceId,String serviceName,OffsetDateTime startsAt,OffsetDateTime endsAt,String status,String reason,boolean emailReminder,boolean whatsappReminder) {}
    private final JdbcTemplate db;
    public AppointmentService(JdbcTemplate db){this.db=db;}
    private Appointment find(long id){return db.queryForObject("SELECT a.*, concat(p.first_name,' ',p.last_name) patient_name, s.name service_name FROM appointment a JOIN patient p ON p.id=a.patient_id LEFT JOIN service s ON s.id=a.service_id WHERE a.id=?",(r,n)->map(r),id);}
    private Appointment map(java.sql.ResultSet r)throws java.sql.SQLException{return new Appointment(r.getLong("id"),r.getLong("patient_id"),r.getString("patient_name"),r.getObject("provider_id",Long.class),r.getObject("service_id",Long.class),r.getString("service_name"),r.getObject("starts_at",OffsetDateTime.class),r.getObject("ends_at",OffsetDateTime.class),r.getString("status"),r.getString("reason"),r.getBoolean("reminder_email_enabled"),r.getBoolean("reminder_whatsapp_enabled"));}
    @Transactional(readOnly=true) public List<Appointment> list(OffsetDateTime from,OffsetDateTime to){return db.query("SELECT a.*, concat(p.first_name,' ',p.last_name) patient_name, s.name service_name FROM appointment a JOIN patient p ON p.id=a.patient_id LEFT JOIN service s ON s.id=a.service_id WHERE a.starts_at>=? AND a.starts_at<? AND a.status<>'CANCELLED' ORDER BY a.starts_at",(r,n)->map(r),Timestamp.from(from.toInstant()),Timestamp.from(to.toInstant()));}
    @Transactional public Appointment create(AppointmentRequest a){validate(a);checkConflict(a,null);Long id=db.queryForObject("INSERT INTO appointment(patient_id,provider_id,service_id,starts_at,ends_at,status,reason,reminder_email_enabled,reminder_whatsapp_enabled) VALUES(?,?,?,?,?,?,?,?,?) RETURNING id",Long.class,a.patientId(),a.providerId(),a.serviceId(),Timestamp.from(a.startsAt().toInstant()),Timestamp.from(a.endsAt().toInstant()),a.status()==null?"SCHEDULED":a.status(),a.reason(),a.emailReminder(),a.whatsappReminder());
        if(a.emailReminder())db.update("INSERT INTO appointment_reminder(appointment_id,channel,scheduled_at) VALUES(?, 'EMAIL', ?)",id,Timestamp.from(a.startsAt().minusDays(1).toInstant()));
        if(a.whatsappReminder())db.update("INSERT INTO appointment_reminder(appointment_id,channel,scheduled_at) VALUES(?, 'WHATSAPP', ?)",id,Timestamp.from(a.startsAt().minusDays(1).toInstant()));
        return find(id);}
    @Transactional public Appointment update(long id,AppointmentRequest a){validate(a);checkConflict(a,id);db.update("UPDATE appointment SET patient_id=?,provider_id=?,service_id=?,starts_at=?,ends_at=?,status=?,reason=?,reminder_email_enabled=?,reminder_whatsapp_enabled=? WHERE id=?",a.patientId(),a.providerId(),a.serviceId(),Timestamp.from(a.startsAt().toInstant()),Timestamp.from(a.endsAt().toInstant()),a.status()==null?"SCHEDULED":a.status(),a.reason(),a.emailReminder(),a.whatsappReminder(),id);db.update("UPDATE appointment_reminder SET status='CANCELLED' WHERE appointment_id=? AND status='PENDING'",id);if(a.emailReminder())db.update("INSERT INTO appointment_reminder(appointment_id,channel,scheduled_at) VALUES(?, 'EMAIL', ?)",id,Timestamp.from(a.startsAt().minusDays(1).toInstant()));if(a.whatsappReminder())db.update("INSERT INTO appointment_reminder(appointment_id,channel,scheduled_at) VALUES(?, 'WHATSAPP', ?)",id,Timestamp.from(a.startsAt().minusDays(1).toInstant()));return find(id);}
    @Transactional public void cancel(long id){db.update("UPDATE appointment SET status='CANCELLED' WHERE id=?",id);db.update("UPDATE appointment_reminder SET status='CANCELLED' WHERE appointment_id=? AND status='PENDING'",id);}
    private void validate(AppointmentRequest a){if(!a.endsAt().isAfter(a.startsAt()))throw new IllegalArgumentException("La hora de fin debe ser posterior a la hora de inicio");}
    private void checkConflict(AppointmentRequest a,Long except){if(a.providerId()==null)return;String sql="SELECT count(*) FROM appointment WHERE provider_id=? AND status<>'CANCELLED' AND starts_at<? AND ends_at>?"+(except==null?"":" AND id<>?");Integer count=except==null?db.queryForObject(sql,Integer.class,a.providerId(),Timestamp.from(a.endsAt().toInstant()),Timestamp.from(a.startsAt().toInstant())):db.queryForObject(sql,Integer.class,a.providerId(),Timestamp.from(a.endsAt().toInstant()),Timestamp.from(a.startsAt().toInstant()),except);if(count!=null&&count>0)throw new IllegalArgumentException("El profesional ya tiene una cita en ese horario");}
}
