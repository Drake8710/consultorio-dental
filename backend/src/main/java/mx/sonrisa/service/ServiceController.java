package mx.sonrisa.service;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;

@RestController @RequestMapping("/api/services")
public class ServiceController {
    private final ClinicServiceCatalog catalog;
    public ServiceController(ClinicServiceCatalog catalog){this.catalog=catalog;}
    @PreAuthorize("hasAuthority('services:read')") @GetMapping public List<ClinicServiceCatalog.Item> list(@RequestParam(required=false) String q,@RequestParam(defaultValue="false") boolean includeInactive){return catalog.list(q,includeInactive);}
    @PreAuthorize("hasAuthority('services:write')") @PostMapping public ClinicServiceCatalog.Item create(@Valid @RequestBody ServiceRequest request){return catalog.create(request);}
    @PreAuthorize("hasAuthority('services:write')") @PutMapping("/{id}") public ClinicServiceCatalog.Item update(@PathVariable long id,@Valid @RequestBody ServiceRequest request){return catalog.update(id,request);}
    @PreAuthorize("hasAuthority('services:delete')") @DeleteMapping("/{id}") public void deactivate(@PathVariable long id){catalog.deactivate(id);}
}
