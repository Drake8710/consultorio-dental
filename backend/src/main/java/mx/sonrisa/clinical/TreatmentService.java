package mx.sonrisa.clinical;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

@Service
public class TreatmentService {
    private final JdbcTemplate db;
    public TreatmentService(JdbcTemplate db){this.db=db;}
    @Transactional(readOnly=true) public List<Map<String,Object>> list(long patientId){return db.query("SELECT t.id,t.patient_id,t.service_id,s.name service_name,t.status,t.notes,t.started_on,t.completed_on FROM treatment t LEFT JOIN service s ON s.id=t.service_id WHERE t.patient_id=? ORDER BY t.started_on DESC NULLS LAST,t.id DESC",(r,n)->{Map<String,Object> x=new java.util.HashMap<>();x.put("id",r.getLong("id"));x.put("patientId",r.getLong("patient_id"));x.put("serviceId",r.getObject("service_id",Long.class));x.put("serviceName",r.getString("service_name"));x.put("status",r.getString("status"));x.put("notes",r.getString("notes"));x.put("startedOn",r.getDate("started_on")==null?null:r.getDate("started_on").toLocalDate());x.put("completedOn",r.getDate("completed_on")==null?null:r.getDate("completed_on").toLocalDate());return x;},patientId);}
    @Transactional public long create(long patientId,TreatmentRequest body){return db.queryForObject("INSERT INTO treatment(patient_id,service_id,status,notes,started_on,completed_on) VALUES(?,?,?,?,?,?) RETURNING id",Long.class,patientId,body.serviceId(),body.status(),body.notes(),body.startedOn(),body.completedOn());}
    @Transactional public void update(long patientId,long id,TreatmentRequest body){db.update("UPDATE treatment SET service_id=?,status=?,notes=?,started_on=?,completed_on=? WHERE patient_id=? AND id=?",body.serviceId(),body.status(),body.notes(),body.startedOn(),body.completedOn(),patientId,id);}
    @Transactional public void remove(long patientId,long id){db.update("UPDATE treatment SET status='CANCELLED' WHERE patient_id=? AND id=?",patientId,id);}
}
