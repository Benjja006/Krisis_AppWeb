package cl.krisis.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

/** API models used by the KRISIS demo application. Audio bytes are deliberately excluded. */
public final class KrisisModels {
    private KrisisModels() {}

    public record SongDto(String id, String title, String artist, String album, String genre,
                          String coverUrl, String audioSource, int durationSeconds,
                          boolean explicit, String releaseDate, List<String> artistIds, List<String> genreIds) {}
    public record ArtistDto(String id, String name, String biography, boolean verified,
                            int songCount, int albumCount) {}
    public record AlbumDto(String id, String title, String artist, String label,
                           String releaseDate, int songCount, String coverUrl, List<String> artistIds) {}
    public record GenreDto(String id, String name, int songCount) {}

    public record UserDto(String id, String username, String email, LocalDate birthDate,
                          String countryCode, boolean premium, Instant registeredAt) {}
    public record AuthResponse(String token, UserDto user) {}
    public record PlaylistDto(String id, String title, String description, boolean publicPlaylist,
                              boolean collaborative, Instant createdAt, String ownerId,
                              int songCount, List<String> songIds, List<String> localTrackHashes,
                              List<LocalPlaylistTrackDto> localTracks) {}
    /** Metadata only. The audio Blob never leaves browser IndexedDB. */
    public record LocalTrackSyncRequest(
        @NotBlank @Pattern(regexp = "(?i)^[a-f0-9]{64}$") String sha256,
        @NotBlank @Size(max=255) String fileName,
        @NotBlank @Size(max=200) String title,
        @Size(max=200) String artist,
        @Size(max=200) String album,
        @Size(max=100) String genre,
        @Size(max=100) String mimeType,
        @Min(1) long sizeBytes,
        @Min(0) Integer durationSeconds
    ) {}
    public record LocalTrackDto(String id, String sha256, String fileName, String title,
                                String artist, String album, String genre, String mimeType,
                                long sizeBytes, Integer durationSeconds, Instant registeredAt) {}
    public record LocalPlayEventRequest(@NotBlank @Pattern(regexp = "(?i)^[a-f0-9]{64}$") String sha256,
                                        @Min(0) Integer listenedSeconds) {}
    public record LocalHistoryEntryDto(String id, String sha256, String title, String artist,
                                       String album, Instant playedAt, int listenedSeconds) {}
    public record LocalFavoriteDto(String sha256, String title, String artist, String album,
                                   Instant addedAt) {}
    /** Metadata for a local audio file attached to a playlist; never contains audio bytes. */
    public record LocalPlaylistTrackDto(String sha256, String title, String artist, String album,
                                        String mimeType, long sizeBytes, Integer durationSeconds) {}
    public record MembershipPlanDto(String code, String name, String description,
                                    int monthlyPrice, String currency, List<String> features) {}
    public record MembershipDto(String planCode, String planName, String status,
                                Instant startedAt, String notice) {}
    public record CosmeticDto(String id, String name, String type, String colorHex,
                              boolean premium, int priceCoins) {}
    public record InventoryItemDto(String id, String cosmeticId, String cosmeticName,
                                   String type, String colorHex, Instant acquiredAt, boolean equipped) {}
    public record RankingEntryDto(int position, String username, String countryCode,
                                  int listeningMinutes) {}
    public record HistoryEntryDto(String id, String songId, String title, String artist,
                                  Instant playedAt, int listenedSeconds) {}
    public record FavoriteDto(String songId, String title, String artist, String album) {}
    public record DashboardDto(int totalListeningMinutes, int favoriteCount, int playlistCount) {}
    public record UserEligibilityDto(boolean adult, String result) {}
    public record ActiveUsersMetricDto(BigDecimal percentage, String period) {}
    public record MembershipReportDto(int totalUsers, int premiumUsers, BigDecimal premiumPercentage,
                                      int freeUsers, BigDecimal freePercentage, String message) {}
    public record PaymentMethodDto(String id, String name, String type, String notice) {}
    public record PaymentTransactionDto(String id, String planCode, String planName, String paymentMethodId,
                                        int amount, String currency, String status, Instant createdAt, String reference) {}
    public record DemoCheckoutResponse(PaymentTransactionDto transaction, MembershipDto membership,
                                       String notice) {}

    public record RegisterRequest(@NotBlank @Size(max=100) String username,
                                  @NotBlank @Email @Size(max=100) String email,
                                  @NotBlank @Size(min=8, max=100) String password,
                                  LocalDate birthDate,
                                  @Size(min=2, max=3) String countryCode) {}
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record ProfileUpdateRequest(@NotBlank @Size(max=100) String username, LocalDate birthDate, @Size(min=2, max=3) String countryCode) {}
    public record PlaylistRequest(@NotBlank @Size(max=100) String title, @Size(max=250) String description,
                                  Boolean publicPlaylist, Boolean collaborative) {}
    public record PlayEventRequest(@NotBlank String songId, @Min(0) Integer listenedSeconds) {}
    public record MembershipActivationRequest(@NotBlank String planCode) {}
    public record DemoCheckoutRequest(@NotBlank String planCode, @NotBlank String paymentMethodId) {}
}
