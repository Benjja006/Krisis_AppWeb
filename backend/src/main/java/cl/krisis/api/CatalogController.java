package cl.krisis.api;

import cl.krisis.model.KrisisModels.*;
import cl.krisis.service.KrisisService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogController {
    private final KrisisService service;
    public CatalogController(KrisisService service) { this.service = service; }
    @GetMapping("/songs") public List<SongDto> songs(@RequestParam(required=false) String q, @RequestParam(required=false) String genre) { return service.songs(q,genre); }
    @GetMapping("/songs/{id}") public SongDto song(@PathVariable String id) { return service.song(id); }
    @GetMapping("/artists") public List<ArtistDto> artists(@RequestParam(required=false) String q) { return service.artists(q); }
    @GetMapping("/albums") public List<AlbumDto> albums(@RequestParam(required=false) String q) { return service.albums(q); }
    @GetMapping("/genres") public List<GenreDto> genres() { return service.genres(); }
}
