package cl.krisis.catalog;

import java.util.List;

/** Port: later implemented by Oracle/Mongo adapters. This starter uses an explicitly temporary in-memory adapter. */
public interface CatalogPort {
    List<SongDto> findAllSongs();
}
