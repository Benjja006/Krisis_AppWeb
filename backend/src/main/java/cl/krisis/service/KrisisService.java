package cl.krisis.service;

import cl.krisis.model.KrisisModels.*;
import cl.krisis.persistence.KrisisRepositoryPort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KrisisService {
    private final KrisisRepositoryPort repository;
    public KrisisService(KrisisRepositoryPort repository) { this.repository = repository; }

    public AuthResponse register(RegisterRequest request) { repository.register(request); return repository.login(new LoginRequest(request.email(), request.password())); }
    public AuthResponse login(LoginRequest request) { return repository.login(request); }
    public void logout(String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) repository.logout(authorization.substring(7).trim());
    }
    public String requireUser(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED,"Inicia sesión para continuar");
        return repository.userIdForToken(authorization.substring(7).trim());
    }
    public UserDto getMe(String auth) { return repository.getUser(requireUser(auth)); }
    public UserDto updateMe(String auth, ProfileUpdateRequest r) { return repository.updateUser(requireUser(auth),r); }
    public UserEligibilityDto eligibility(String auth) { return repository.getEligibility(requireUser(auth)); }

    public List<SongDto> songs(String q,String genre) { return repository.findSongs(q,genre); }
    public SongDto song(String id) { return repository.findSong(id); }
    public List<ArtistDto> artists(String q) { return repository.findArtists(q); }
    public List<AlbumDto> albums(String q) { return repository.findAlbums(q); }
    public List<GenreDto> genres() { return repository.findGenres(); }

    public List<PlaylistDto> playlists(String auth) { return repository.getPlaylists(requireUser(auth)); }
    public PlaylistDto playlist(String auth,String id) { return repository.getPlaylist(requireUser(auth),id); }
    public PlaylistDto createPlaylist(String auth,PlaylistRequest r) { return repository.createPlaylist(requireUser(auth),r); }
    public PlaylistDto updatePlaylist(String auth,String id,PlaylistRequest r) { return repository.updatePlaylist(requireUser(auth),id,r); }
    public void deletePlaylist(String auth,String id) { repository.deletePlaylist(requireUser(auth),id); }
    public PlaylistDto addSong(String auth,String id,String songId) { return repository.addSongToPlaylist(requireUser(auth),id,songId); }
    public PlaylistDto removeSong(String auth,String id,String songId) { return repository.removeSongFromPlaylist(requireUser(auth),id,songId); }
    public PlaylistDto addLocalTrack(String auth, String playlistId, String sha256) { return repository.addLocalTrackToPlaylist(requireUser(auth), playlistId, sha256); }
    public PlaylistDto removeLocalTrack(String auth, String playlistId, String sha256) { return repository.removeLocalTrackFromPlaylist(requireUser(auth), playlistId, sha256); }

    public List<LocalTrackDto> localTracks(String auth) { return repository.getLocalTracks(requireUser(auth)); }
    public List<LocalTrackDto> syncLocalTracks(String auth, List<LocalTrackSyncRequest> tracks) { return repository.syncLocalTracks(requireUser(auth), tracks); }
    public List<LocalFavoriteDto> localFavorites(String auth) { return repository.getLocalFavorites(requireUser(auth)); }
    public boolean addLocalFavorite(String auth, String sha256) { return repository.addLocalFavorite(requireUser(auth), sha256); }
    public void removeLocalFavorite(String auth, String sha256) { repository.removeLocalFavorite(requireUser(auth), sha256); }
    public List<LocalHistoryEntryDto> localHistory(String auth) { return repository.getLocalHistory(requireUser(auth)); }
    public LocalHistoryEntryDto addLocalHistory(String auth, LocalPlayEventRequest request) { return repository.addLocalHistory(requireUser(auth), request); }

    public List<FavoriteDto> favorites(String auth) { return repository.getFavorites(requireUser(auth)); }
    public boolean addFavorite(String auth,String id) { return repository.addFavorite(requireUser(auth),id); }
    public void removeFavorite(String auth,String id) { repository.removeFavorite(requireUser(auth),id); }
    public List<HistoryEntryDto> history(String auth) { return repository.getHistory(requireUser(auth)); }
    public HistoryEntryDto addHistory(String auth,PlayEventRequest r) { return repository.addHistory(requireUser(auth),r); }
    public DashboardDto dashboard(String auth) { return repository.dashboard(requireUser(auth)); }

    public List<MembershipPlanDto> plans() { return repository.getPlans(); }
    public MembershipDto membership(String auth) { return repository.getMembership(requireUser(auth)); }
    public MembershipReportDto membershipReport(String auth) { requireUser(auth); return repository.getMembershipReport(); }
    public ActiveUsersMetricDto activeUsersMetric() { return repository.getActiveUsersMetric(); }
    public MembershipDto activateMembership(String auth,MembershipActivationRequest r) {
        if ("PREMIUM".equalsIgnoreCase(r.planCode())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,
                "El plan Premium requiere usar el checkout de demostración.");
        }
        return repository.activateMembership(requireUser(auth), r.planCode());
    }
    public List<CosmeticDto> cosmetics() { return repository.getCosmetics(); }
    public List<InventoryItemDto> inventory(String auth) { return repository.getInventory(requireUser(auth)); }
    public InventoryItemDto purchaseCosmetic(String auth,String id) { return repository.purchaseCosmetic(requireUser(auth),id); }
    public InventoryItemDto equipCosmetic(String auth,String id) { return repository.equipCosmetic(requireUser(auth),id); }
    public List<RankingEntryDto> ranking(String countryCode, Integer limit) { return repository.getRanking(countryCode, limit == null ? 20 : limit); }
    public List<PaymentMethodDto> paymentMethods(String auth) { return repository.getPaymentMethods(requireUser(auth)); }
    public List<PaymentTransactionDto> transactions(String auth) { return repository.getTransactions(requireUser(auth)); }
    public DemoCheckoutResponse checkoutDemo(String auth, DemoCheckoutRequest request) { return repository.checkoutDemo(requireUser(auth), request); }
}
