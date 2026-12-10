package cl.krisis.persistence;

import cl.krisis.model.KrisisModels.*;
import java.util.List;

/** Account-owned metadata and activity for audio files that remain in browser IndexedDB. */
public interface LocalLibraryRepositoryPort {
    List<LocalTrackDto> getLocalTracks(String userId);
    List<LocalTrackDto> syncLocalTracks(String userId, List<LocalTrackSyncRequest> tracks);
    List<LocalFavoriteDto> getLocalFavorites(String userId);
    boolean addLocalFavorite(String userId, String sha256);
    void removeLocalFavorite(String userId, String sha256);
    List<LocalHistoryEntryDto> getLocalHistory(String userId);
    LocalHistoryEntryDto addLocalHistory(String userId, LocalPlayEventRequest request);
}
