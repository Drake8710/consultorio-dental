package mx.sonrisa.patient;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PatientService {
    private final PatientRepository patients;

    public PatientService(PatientRepository patients) {
        this.patients = patients;
    }

    @Transactional(readOnly = true)
    public List<Patient> search(String query) {
        return patients.search(query);
    }

    @Transactional(readOnly = true)
    public Patient get(long id) {
        return patients.findById(id);
    }

    @Transactional
    public Patient create(PatientRequest request) {
        return patients.create(request);
    }

    @Transactional
    public Patient update(long id, PatientRequest request) {
        return patients.update(id, request);
    }

    @Transactional
    public void deactivate(long id) {
        patients.deactivate(id);
    }
}
