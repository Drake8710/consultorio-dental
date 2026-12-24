package mx.sonrisa.patient;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {
    @Mock private PatientRepository patients;
    @InjectMocks private PatientService service;

    @Test
    void searchDelegatesQueryAndReturnsRepositoryResults() {
        List<Patient> expected = List.of(new Patient(7, "Elena", "Ríos", null, null, null, null, null, null, null, true));
        when(patients.search("Elena")).thenReturn(expected);

        List<Patient> result = service.search("Elena");

        assertSame(expected, result);
        verify(patients).search("Elena");
    }

    @Test
    void deactivateDelegatesToRepository() {
        service.deactivate(7);

        verify(patients).deactivate(7);
    }
}
