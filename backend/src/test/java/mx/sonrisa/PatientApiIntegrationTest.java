package mx.sonrisa;

import mx.sonrisa.patient.Patient;
import mx.sonrisa.patient.PatientController;
import mx.sonrisa.patient.PatientRequest;
import mx.sonrisa.patient.PatientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HTTP/controller integration tests that do not require an external database or Docker. */
@ExtendWith(MockitoExtension.class)
class PatientApiIntegrationTest {
    @Mock private PatientService patientService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new PatientController(patientService)).build();
    }

    @Test
    void searchEndpointReturnsPatientsAsJson() throws Exception {
        when(patientService.search("María")).thenReturn(List.of(
                new Patient(4, "María", "López", LocalDate.parse("1990-04-12"), "O+", "Femenino",
                        "5512345678", "maria@example.test", "Centro", "5550000000", true)));

        mvc.perform(get("/api/patients").param("q", "María"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(4))
                .andExpect(jsonPath("$[0].firstName").value("María"));

        verify(patientService).search("María");
    }

    @Test
    void createEndpointValidatesRequestAndReturnsCreatedPatient() throws Exception {
        PatientRequest request = new PatientRequest("Ana", "Pérez", LocalDate.parse("1992-01-02"),
                "A+", "Femenino", "5512345678", "ana@example.test", "Centro", "5550000000", true);
        when(patientService.create(any())).thenReturn(new Patient(8, "Ana", "Pérez", request.birthDate(),
                request.bloodType(), request.sex(), request.phone(), request.email(), request.address(),
                request.emergencyContact(), true));

        mvc.perform(post("/api/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ana\",\"lastName\":\"Pérez\",\"birthDate\":\"1992-01-02\","
                                + "\"bloodType\":\"A+\",\"sex\":\"Femenino\",\"phone\":\"5512345678\","
                                + "\"email\":\"ana@example.test\",\"address\":\"Centro\","
                                + "\"emergencyContact\":\"5550000000\",\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(8))
                .andExpect(jsonPath("$.firstName").value("Ana"));

        verify(patientService).create(any());
    }

    @Test
    void createEndpointRejectsMissingRequiredNames() throws Exception {
        mvc.perform(post("/api/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"lastName\":\"\"}"))
                .andExpect(status().isBadRequest());
    }
}
