package cl.krisis.api;

import cl.krisis.model.KrisisModels.*;
import cl.krisis.service.KrisisService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/playlists")
public class PlaylistController {
    private final KrisisService service;
    public PlaylistController(KrisisService service) { this.service=service; }
    @GetMapping public List<PlaylistDto> list(@RequestHeader(value="Authorization",required=false) String auth) { return service.playlists(auth); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public PlaylistDto create(@RequestHeader(value="Authorization",required=false) String auth,@Valid @RequestBody PlaylistRequest r) { return service.createPlaylist(auth,r); }
    @GetMapping("/{id}") public PlaylistDto get(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String id) { return service.playlist(auth,id); }
    @PutMapping("/{id}") public PlaylistDto update(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String id,@Valid @RequestBody PlaylistRequest r) { return service.updatePlaylist(auth,id,r); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String id) { service.deletePlaylist(auth,id); }
    @PostMapping("/{id}/songs/{songId}") public PlaylistDto addSong(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String id,@PathVariable String songId) { return service.addSong(auth,id,songId); }
    @DeleteMapping("/{id}/songs/{songId}") public PlaylistDto removeSong(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String id,@PathVariable String songId) { return service.removeSong(auth,id,songId); }
    @PostMapping("/{id}/local-tracks/{sha256}") public PlaylistDto addLocalTrack(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String id,@PathVariable String sha256) { return service.addLocalTrack(auth,id,sha256); }
    @DeleteMapping("/{id}/local-tracks/{sha256}") public PlaylistDto removeLocalTrack(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String id,@PathVariable String sha256) { return service.removeLocalTrack(auth,id,sha256); }
}
