package mx.sonrisa.clinical;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import mx.sonrisa.security.TokenService;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/patients/{patientId}/clinical")
public class ClinicalController {
    public record NoteRequest(@NotBlank String type,@NotBlank String body){}
    public record ToothRequest(@NotBlank String toothCode,String surface,@NotBlank String condition,String notes){}
    public record DiagnosisRequest(String toothCode,@NotBlank String description){}
    private final ClinicalService service;
    public ClinicalController(ClinicalService service){this.service=service;}
    @PreAuthorize("hasAuthority('clinical:read')") @GetMapping("/history") public Map<String,Object> history(@PathVariable long patientId){return service.history(patientId);}
    @PreAuthorize("hasAuthority('clinical:write')") @PutMapping("/history") public void history(@PathVariable long patientId,@Valid @RequestBody ClinicalRequest body){service.saveHistory(patientId,body);}
    @PreAuthorize("hasAuthority('clinical:read')") @GetMapping("/notes") public List<Map<String,Object>> notes(@PathVariable long patientId){return service.notes(patientId);}
    @PreAuthorize("hasAuthority('clinical:write')") @PostMapping("/notes") public Map<String,Long> addNote(@PathVariable long patientId,@Valid @RequestBody NoteRequest body,@AuthenticationPrincipal TokenService.Identity user){return Map.of("id",service.addNote(patientId,user.id(),body.type(),body.body()));}
    @PreAuthorize("hasAuthority('clinical:read')") @GetMapping("/odontogram") public List<Map<String,Object>> odontogram(@PathVariable long patientId){return service.odontogram(patientId);}
    @PreAuthorize("hasAuthority('clinical:write')") @PutMapping("/odontogram") public void updateTooth(@PathVariable long patientId,@Valid @RequestBody ToothRequest body){service.updateTooth(patientId,body.toothCode(),body.surface(),body.condition(),body.notes());}
    @PreAuthorize("hasAuthority('clinical:read')") @GetMapping("/diagnoses") public List<Map<String,Object>> diagnoses(@PathVariable long patientId){return service.diagnoses(patientId);}
    @PreAuthorize("hasAuthority('clinical:write')") @PostMapping("/diagnoses") public Map<String,Long> addDiagnosis(@PathVariable long patientId,@Valid @RequestBody DiagnosisRequest body){return Map.of("id",service.addDiagnosis(patientId,body.toothCode(),body.description()));}
}
