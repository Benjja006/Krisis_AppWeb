package cl.krisis.catalog;

import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CatalogService {
    private final CatalogPort catalogPort;
    public CatalogService(CatalogPort catalogPort) { this.catalogPort = catalogPort; }
    public List<SongDto> getSongs() { return catalogPort.findAllSongs(); }
}
