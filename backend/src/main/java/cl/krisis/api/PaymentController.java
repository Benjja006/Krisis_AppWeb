package cl.krisis.api;

import cl.krisis.model.KrisisModels.*;
import cl.krisis.service.KrisisService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final KrisisService service;
    public PaymentController(KrisisService service) { this.service = service; }

    @GetMapping("/methods")
    public List<PaymentMethodDto> methods(@RequestHeader(value="Authorization", required=false) String auth) {
        return service.paymentMethods(auth);
    }

    @GetMapping("/transactions")
    public List<PaymentTransactionDto> transactions(@RequestHeader(value="Authorization", required=false) String auth) {
        return service.transactions(auth);
    }

    @PostMapping("/checkout")
    public DemoCheckoutResponse checkout(@RequestHeader(value="Authorization", required=false) String auth,
                                         @Valid @RequestBody DemoCheckoutRequest request) {
        return service.checkoutDemo(auth, request);
    }
}
