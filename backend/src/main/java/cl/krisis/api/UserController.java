package cl.krisis.api;

import cl.krisis.model.KrisisModels.*;
import cl.krisis.service.KrisisService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/users/me")
public class UserController {
    private final KrisisService service;
    public UserController(KrisisService service) { this.service=service; }
    @GetMapping public UserDto me(@RequestHeader(value="Authorization",required=false) String auth) { return service.getMe(auth); }
    @GetMapping("/eligibility") public UserEligibilityDto eligibility(@RequestHeader(value="Authorization",required=false) String auth) { return service.eligibility(auth); }
    @PutMapping public UserDto update(@RequestHeader(value="Authorization",required=false) String auth,@Valid @RequestBody ProfileUpdateRequest r) { return service.updateMe(auth,r); }
    @GetMapping("/local-tracks") public List<LocalTrackDto> localTracks(@RequestHeader(value="Authorization",required=false) String auth) { return service.localTracks(auth); }
    @PostMapping("/local-tracks/sync") public List<LocalTrackDto> syncLocalTracks(@RequestHeader(value="Authorization",required=false) String auth, @Valid @RequestBody List<@Valid LocalTrackSyncRequest> tracks) { return service.syncLocalTracks(auth, tracks); }
    @GetMapping("/local-favorites") public List<LocalFavoriteDto> localFavorites(@RequestHeader(value="Authorization",required=false) String auth) { return service.localFavorites(auth); }
    @PostMapping("/local-favorites/{sha256}") @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> localFavorite(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String sha256) { return Map.of("added",service.addLocalFavorite(auth,sha256)); }
    @DeleteMapping("/local-favorites/{sha256}") @ResponseStatus(HttpStatus.NO_CONTENT) public void removeLocalFavorite(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String sha256) { service.removeLocalFavorite(auth,sha256); }
    @GetMapping("/local-history") public List<LocalHistoryEntryDto> localHistory(@RequestHeader(value="Authorization",required=false) String auth) { return service.localHistory(auth); }
    @PostMapping("/local-history") @ResponseStatus(HttpStatus.CREATED) public LocalHistoryEntryDto localPlay(@RequestHeader(value="Authorization",required=false) String auth,@Valid @RequestBody LocalPlayEventRequest request) { return service.addLocalHistory(auth,request); }
    @GetMapping("/favorites") public List<FavoriteDto> favorites(@RequestHeader(value="Authorization",required=false) String auth) { return service.favorites(auth); }
    @PostMapping("/favorites/{songId}") @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> favorite(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String songId) { return Map.of("added",service.addFavorite(auth,songId)); }
    @DeleteMapping("/favorites/{songId}") @ResponseStatus(HttpStatus.NO_CONTENT) public void unfavorite(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String songId) { service.removeFavorite(auth,songId); }
    @GetMapping("/history") public List<HistoryEntryDto> history(@RequestHeader(value="Authorization",required=false) String auth) { return service.history(auth); }
    @PostMapping("/history") @ResponseStatus(HttpStatus.CREATED) public HistoryEntryDto play(@RequestHeader(value="Authorization",required=false) String auth,@Valid @RequestBody PlayEventRequest r) { return service.addHistory(auth,r); }
    @GetMapping("/dashboard") public DashboardDto dashboard(@RequestHeader(value="Authorization",required=false) String auth) { return service.dashboard(auth); }
}
