package cl.krisis.persistence;

import cl.krisis.model.KrisisModels.*;
import java.util.List;

/** User playlist boundary, backed by Oracle in the oracle profile and memory in demo. */
public interface PlaylistRepositoryPort {
    PlaylistDto createPlaylist(String userId, PlaylistRequest request);
    List<PlaylistDto> getPlaylists(String userId);
    PlaylistDto getPlaylist(String userId, String id);
    PlaylistDto updatePlaylist(String userId, String id, PlaylistRequest request);
    void deletePlaylist(String userId, String id);
    PlaylistDto addSongToPlaylist(String userId, String id, String songId);
    PlaylistDto removeSongFromPlaylist(String userId, String id, String songId);
    PlaylistDto addLocalTrackToPlaylist(String userId, String playlistId, String sha256);
    PlaylistDto removeLocalTrackFromPlaylist(String userId, String playlistId, String sha256);
}
