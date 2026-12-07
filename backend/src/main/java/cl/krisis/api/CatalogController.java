package cl.krisis.api;

import cl.krisis.catalog.CatalogService;
import cl.krisis.catalog.SongDto;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
@CrossOrigin(origins = "${krisis.cors.allowed-origin:http://localhost:5173}")
public class CatalogController {
    private final CatalogService catalogService;
    public CatalogController(CatalogService catalogService) { this.catalogService = catalogService; }
    @GetMapping("/songs")
    public List<SongDto> songs() { return catalogService.getSongs(); }
}
