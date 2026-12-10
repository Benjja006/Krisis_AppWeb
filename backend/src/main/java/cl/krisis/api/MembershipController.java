package cl.krisis.api;

import cl.krisis.model.KrisisModels.*;
import cl.krisis.service.KrisisService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/membership")
public class MembershipController {
    private final KrisisService service;
    public MembershipController(KrisisService service) { this.service=service; }
    @GetMapping("/plans") public List<MembershipPlanDto> plans() { return service.plans(); }
    @GetMapping("/me") public MembershipDto current(@RequestHeader(value="Authorization",required=false) String auth) { return service.membership(auth); }
    @GetMapping("/report") public MembershipReportDto report(@RequestHeader(value="Authorization",required=false) String auth) { return service.membershipReport(auth); }
    @GetMapping("/metrics/active-users") public ActiveUsersMetricDto activeUsersMetric() { return service.activeUsersMetric(); }
    @PostMapping("/activate") public MembershipDto activate(@RequestHeader(value="Authorization",required=false) String auth,@Valid @RequestBody MembershipActivationRequest r) { return service.activateMembership(auth,r); }
}
