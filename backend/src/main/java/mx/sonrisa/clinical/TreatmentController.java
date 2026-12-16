package mx.sonrisa.clinical;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/patients/{patientId}/treatments")
public class TreatmentController {
    private final TreatmentService service;
    public TreatmentController(TreatmentService service){this.service=service;}
    @PreAuthorize("hasAuthority('clinical:read')") @GetMapping public List<Map<String,Object>> list(@PathVariable long patientId){return service.list(patientId);}
    @PreAuthorize("hasAuthority('clinical:write')") @PostMapping public Map<String,Long> create(@PathVariable long patientId,@Valid @RequestBody TreatmentRequest body){return Map.of("id",service.create(patientId,body));}
    @PreAuthorize("hasAuthority('clinical:write')") @PutMapping("/{id}") public void update(@PathVariable long patientId,@PathVariable long id,@Valid @RequestBody TreatmentRequest body){service.update(patientId,id,body);}
    @PreAuthorize("hasAuthority('clinical:write')") @DeleteMapping("/{id}") public void remove(@PathVariable long patientId,@PathVariable long id){service.remove(patientId,id);}
}
