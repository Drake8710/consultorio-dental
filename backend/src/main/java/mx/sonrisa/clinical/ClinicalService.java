package mx.sonrisa.clinical;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

@Service
public class ClinicalService {
    private final JdbcTemplate db;
    public ClinicalService(JdbcTemplate db){this.db=db;}
    @Transactional(readOnly=true) public Map<String,Object> history(long patientId){var m=db.query("SELECT * FROM medical_history WHERE patient_id=?",(r,n)->Map.<String,Object>of("allergies",v(r.getString("allergies")),"medicalConditions",v(r.getString("conditions")),"medications",v(r.getString("medications")),"medicalNotes",v(r.getString("notes"))),patientId);var d=db.query("SELECT * FROM dental_history WHERE patient_id=?",(r,n)->Map.<String,Object>of("previousTreatments",v(r.getString("previous_treatments")),"hygieneHabits",v(r.getString("hygiene_habits")),"dentalNotes",v(r.getString("notes"))),patientId);return Map.of("medical",m.isEmpty()?Map.of():m.get(0),"dental",d.isEmpty()?Map.of():d.get(0));}
    @Transactional public void saveHistory(long patientId,ClinicalRequest c){db.update("INSERT INTO medical_history(patient_id,allergies,conditions,medications,notes) VALUES(?,?,?,?,?) ON CONFLICT(patient_id) DO UPDATE SET allergies=EXCLUDED.allergies,conditions=EXCLUDED.conditions,medications=EXCLUDED.medications,notes=EXCLUDED.notes",patientId,c.allergies(),c.medicalConditions(),c.medications(),c.medicalNotes());db.update("INSERT INTO dental_history(patient_id,previous_treatments,hygiene_habits,notes) VALUES(?,?,?,?) ON CONFLICT(patient_id) DO UPDATE SET previous_treatments=EXCLUDED.previous_treatments,hygiene_habits=EXCLUDED.hygiene_habits,notes=EXCLUDED.notes",patientId,c.previousTreatments(),c.hygieneHabits(),c.dentalNotes());}
    @Transactional(readOnly=true) public List<Map<String,Object>> notes(long id){return db.query("SELECT n.id,n.note_type,n.body,n.created_at,u.full_name author FROM clinical_note n LEFT JOIN app_user u ON u.id=n.author_id WHERE n.patient_id=? ORDER BY n.created_at DESC",(r,n)->Map.of("id",r.getLong("id"),"type",r.getString("note_type"),"body",r.getString("body"),"createdAt",r.getObject("created_at",java.time.OffsetDateTime.class),"author",v(r.getString("author"))),id);}
    @Transactional public long addNote(long id,long authorId,String type,String body){return db.queryForObject("INSERT INTO clinical_note(patient_id,author_id,note_type,body) VALUES(?,?,?,?) RETURNING id",Long.class,id,authorId,type,body);}
    @Transactional(readOnly=true) public List<Map<String,Object>> odontogram(long id){return db.query("SELECT id,tooth_code,surface,condition,notes,updated_at FROM odontogram_entry WHERE patient_id=? ORDER BY tooth_code,surface",(r,n)->Map.of("id",r.getLong("id"),"toothCode",r.getString("tooth_code"),"surface",v(r.getString("surface")),"condition",r.getString("condition"),"notes",v(r.getString("notes")),"updatedAt",r.getObject("updated_at",java.time.OffsetDateTime.class)),id);}
    @Transactional public void updateTooth(long id,String tooth,String surface,String condition,String notes){db.update("INSERT INTO odontogram_entry(patient_id,tooth_code,surface,condition,notes) VALUES(?,?,?,?,?) ON CONFLICT(patient_id,tooth_code,surface) DO UPDATE SET condition=EXCLUDED.condition,notes=EXCLUDED.notes,updated_at=now()",id,tooth,surface,condition,notes);}
    @Transactional(readOnly=true) public List<Map<String,Object>> diagnoses(long id){return db.query("SELECT id,tooth_code,description,diagnosed_on FROM diagnosis WHERE patient_id=? ORDER BY diagnosed_on DESC",(r,n)->Map.of("id",r.getLong("id"),"toothCode",v(r.getString("tooth_code")),"description",r.getString("description"),"diagnosedOn",r.getDate("diagnosed_on").toLocalDate()),id);}
    @Transactional public long addDiagnosis(long id,String tooth,String description){return db.queryForObject("INSERT INTO diagnosis(patient_id,tooth_code,description) VALUES(?,?,?) RETURNING id",Long.class,id,tooth,description);}
    private String v(String s){return s==null?"":s;}
}
