package cl.krisis.persistence;

import cl.krisis.model.KrisisModels.*;
import java.util.List;

/** Catalog read boundary. Oracle is the temporary source; MongoDB will replace it in the next phase. */
public interface CatalogRepositoryPort {
    List<SongDto> findSongs(String q, String genre);
    SongDto findSong(String id);
    List<ArtistDto> findArtists(String q);
    List<AlbumDto> findAlbums(String q);
    List<GenreDto> findGenres();
}
