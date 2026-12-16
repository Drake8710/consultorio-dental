package mx.sonrisa.patient;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class PatientService {
    public record Patient(long id, String firstName, String lastName, java.time.LocalDate birthDate, String bloodType,
            String sex, String phone, String email, String address, String emergencyContact, boolean active) {}
    private final JdbcTemplate db;
    private final RowMapper<Patient> mapper = (rs, n) -> new Patient(rs.getLong("id"), rs.getString("first_name"), rs.getString("last_name"), rs.getDate("birth_date") == null ? null : rs.getDate("birth_date").toLocalDate(), rs.getString("blood_type"), rs.getString("sex"), rs.getString("phone"), rs.getString("email"), rs.getString("address"), rs.getString("emergency_contact"), rs.getBoolean("active"));
    public PatientService(JdbcTemplate db) { this.db = db; }
    @Transactional(readOnly=true) public List<Patient> search(String q) { String term = "%" + (q == null ? "" : q.trim()) + "%"; return db.query("SELECT * FROM patient WHERE active = TRUE AND (first_name ILIKE ? OR last_name ILIKE ? OR phone ILIKE ?) ORDER BY last_name, first_name LIMIT 500", mapper, term, term, term); }
    @Transactional(readOnly=true) public Patient get(long id) { return db.queryForObject("SELECT * FROM patient WHERE id = ?", mapper, id); }
    @Transactional public Patient create(PatientRequest p) { Long id = db.queryForObject("INSERT INTO patient(first_name,last_name,birth_date,blood_type,sex,phone,email,address,emergency_contact,active) VALUES(?,?,?,?,?,?,?,?,?,?) RETURNING id", Long.class, p.firstName(), p.lastName(), p.birthDate(), p.bloodType(), p.sex(), p.phone(), p.email(), p.address(), p.emergencyContact(), p.active() == null || p.active()); return get(id); }
    @Transactional public Patient update(long id, PatientRequest p) { db.update("UPDATE patient SET first_name=?,last_name=?,birth_date=?,blood_type=?,sex=?,phone=?,email=?,address=?,emergency_contact=?,active=?,updated_at=now() WHERE id=?", p.firstName(), p.lastName(), p.birthDate(), p.bloodType(), p.sex(), p.phone(), p.email(), p.address(), p.emergencyContact(), p.active() == null || p.active(), id); return get(id); }
    @Transactional public void deactivate(long id) { db.update("UPDATE patient SET active=FALSE,updated_at=now() WHERE id=?", id); }
}
