package mx.sonrisa.quote;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/quotes")
public class QuoteController {
    private final QuoteService service;
    public QuoteController(QuoteService service){this.service=service;}
    @PreAuthorize("hasAuthority('quotes:read')") @GetMapping public List<QuoteService.Quote> list(@RequestParam(required=false)String q){return service.list(q);}
    @PreAuthorize("hasAuthority('quotes:read')") @GetMapping("/{id}") public QuoteService.Quote get(@PathVariable long id){return service.get(id);}
    @PreAuthorize("hasAuthority('quotes:write')") @PostMapping public QuoteService.Quote create(@Valid @RequestBody QuoteRequest body,Authentication auth){return service.create(body,auth);}
    @PreAuthorize("hasAuthority('quotes:write')") @PutMapping("/{id}") public QuoteService.Quote update(@PathVariable long id,@Valid @RequestBody QuoteRequest body){return service.update(id,body);}
    @PreAuthorize("hasAuthority('quotes:write')") @PatchMapping("/{id}/status") public QuoteService.Quote status(@PathVariable long id,@RequestParam String value){return service.status(id,value);}
    @PreAuthorize("hasAuthority('quotes:delete')") @DeleteMapping("/{id}") public void delete(@PathVariable long id){service.delete(id);}
}
