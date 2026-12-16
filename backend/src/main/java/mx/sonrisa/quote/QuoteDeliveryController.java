package mx.sonrisa.quote;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/quotes")
public class QuoteDeliveryController {
    private final QuoteDeliveryService delivery;
    public QuoteDeliveryController(QuoteDeliveryService delivery){this.delivery=delivery;}
    @PreAuthorize("hasAuthority('quotes:write')") @PostMapping("/{id}/send") public QuoteService.Quote send(@PathVariable long id,@RequestParam QuoteDeliveryService.Channel channel){return delivery.send(id,channel);}
}
