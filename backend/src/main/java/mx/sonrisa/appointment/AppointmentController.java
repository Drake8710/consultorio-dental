package mx.sonrisa.appointment;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.OffsetDateTime;
import java.util.List;

@RestController @RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentService service;
    public AppointmentController(AppointmentService service){this.service=service;}
    @PreAuthorize("hasAuthority('appointments:read')") @GetMapping public List<AppointmentService.Appointment> list(@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to){return service.list(from,to);}
    @PreAuthorize("hasAuthority('appointments:write')") @PostMapping public AppointmentService.Appointment create(@Valid @RequestBody AppointmentRequest body){return service.create(body);}
    @PreAuthorize("hasAuthority('appointments:write')") @PutMapping("/{id}") public AppointmentService.Appointment update(@PathVariable long id,@Valid @RequestBody AppointmentRequest body){return service.update(id,body);}
    @PreAuthorize("hasAuthority('appointments:delete')") @DeleteMapping("/{id}") public void cancel(@PathVariable long id){service.cancel(id);}
}
