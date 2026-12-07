package cl.krisis.catalog;

import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class TemporaryCatalogAdapter implements CatalogPort {
    @Override
    public List<SongDto> findAllSongs() {
        return List.of(
            new SongDto("demo-001", "Luz de invierno", "KRISIS Studio", "Sesiones demo", "Ambient", null, null, 0),
            new SongDto("demo-002", "Frecuencia", "KRISIS Studio", "Sesiones demo", "Electronic", null, null, 0),
            new SongDto("demo-003", "Último tren", "KRISIS Studio", "Sesiones demo", "Pop", null, null, 0)
        );
    }
}
