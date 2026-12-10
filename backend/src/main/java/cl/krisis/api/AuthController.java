package cl.krisis.api;

import cl.krisis.model.KrisisModels.*;
import cl.krisis.service.KrisisService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final KrisisService service;
    public AuthController(KrisisService service) { this.service=service; }
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) public AuthResponse register(@Valid @RequestBody RegisterRequest r) { return service.register(r); }
    @PostMapping("/login") public AuthResponse login(@Valid @RequestBody LoginRequest r) { return service.login(r); }
    @PostMapping("/logout") public java.util.Map<String,String> logout(@RequestHeader(value="Authorization",required=false) String auth) { service.logout(auth); return java.util.Map.of("status","logged_out"); }
}
