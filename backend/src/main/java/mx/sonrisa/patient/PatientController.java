package mx.sonrisa.patient;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;

@RestController @RequestMapping("/api/patients")
public class PatientController {
    private final PatientService service;
    public PatientController(PatientService service) { this.service = service; }
    @PreAuthorize("hasAuthority('patients:read')") @GetMapping public List<PatientService.Patient> search(@RequestParam(required=false) String q) { return service.search(q); }
    @PreAuthorize("hasAuthority('patients:read')") @GetMapping("/{id}") public PatientService.Patient get(@PathVariable long id) { return service.get(id); }
    @PreAuthorize("hasAuthority('patients:write')") @PostMapping public PatientService.Patient create(@Valid @RequestBody PatientRequest request) { return service.create(request); }
    @PreAuthorize("hasAuthority('patients:write')") @PutMapping("/{id}") public PatientService.Patient update(@PathVariable long id, @Valid @RequestBody PatientRequest request) { return service.update(id, request); }
    @PreAuthorize("hasAuthority('patients:delete')") @DeleteMapping("/{id}") public void deactivate(@PathVariable long id) { service.deactivate(id); }
}
