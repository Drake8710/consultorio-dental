package mx.sonrisa.patient;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class JdbcPatientRepository implements PatientRepository {
    private static final String SELECT_COLUMNS = "SELECT * FROM patient";
    private static final RowMapper<Patient> MAPPER = (rs, row) -> new Patient(
            rs.getLong("id"), rs.getString("first_name"), rs.getString("last_name"),
            rs.getDate("birth_date") == null ? null : rs.getDate("birth_date").toLocalDate(),
            rs.getString("blood_type"), rs.getString("sex"), rs.getString("phone"), rs.getString("email"),
            rs.getString("address"), rs.getString("emergency_contact"), rs.getBoolean("active"));

    private final JdbcTemplate db;

    public JdbcPatientRepository(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public List<Patient> search(String query) {
        String term = "%" + (query == null ? "" : query.trim()) + "%";
        return db.query(SELECT_COLUMNS + " WHERE active=TRUE AND (first_name ILIKE ? OR last_name ILIKE ? OR phone ILIKE ?)"
                + " ORDER BY last_name,first_name LIMIT 500", MAPPER, term, term, term);
    }

    @Override
    public Patient findById(long id) {
        return db.queryForObject(SELECT_COLUMNS + " WHERE id=?", MAPPER, id);
    }

    @Override
    public Patient create(PatientRequest p) {
        Long id = db.queryForObject("INSERT INTO patient(first_name,last_name,birth_date,blood_type,sex,phone,email,address,emergency_contact,active)"
                + " VALUES(?,?,?,?,?,?,?,?,?,?) RETURNING id", Long.class, p.firstName(), p.lastName(), p.birthDate(),
                p.bloodType(), p.sex(), p.phone(), p.email(), p.address(), p.emergencyContact(), p.active() == null || p.active());
        return findById(id);
    }

    @Override
    public Patient update(long id, PatientRequest p) {
        db.update("UPDATE patient SET first_name=?,last_name=?,birth_date=?,blood_type=?,sex=?,phone=?,email=?,address=?,emergency_contact=?,active=?,updated_at=now() WHERE id=?",
                p.firstName(), p.lastName(), p.birthDate(), p.bloodType(), p.sex(), p.phone(), p.email(),
                p.address(), p.emergencyContact(), p.active() == null || p.active(), id);
        return findById(id);
    }

    @Override
    public void deactivate(long id) {
        db.update("UPDATE patient SET active=FALSE,updated_at=now() WHERE id=?", id);
    }
}
