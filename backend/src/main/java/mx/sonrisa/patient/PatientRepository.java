package mx.sonrisa.patient;

import java.util.List;

public interface PatientRepository {
    List<Patient> search(String query);
    Patient findById(long id);
    Patient create(PatientRequest request);
    Patient update(long id, PatientRequest request);
    void deactivate(long id);
}
