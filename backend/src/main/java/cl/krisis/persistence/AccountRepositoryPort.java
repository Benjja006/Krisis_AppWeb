package cl.krisis.persistence;

import cl.krisis.model.KrisisModels.*;
import java.util.List;

/** Account, profile, favorites and history boundary; implemented by the Oracle and demo adapters. */
public interface AccountRepositoryPort {
    UserDto register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    String userIdForToken(String token);
    void logout(String token);
    UserDto getUser(String userId);
    UserDto updateUser(String userId, ProfileUpdateRequest request);
    List<FavoriteDto> getFavorites(String userId);
    boolean addFavorite(String userId, String songId);
    void removeFavorite(String userId, String songId);
    List<HistoryEntryDto> getHistory(String userId);
    HistoryEntryDto addHistory(String userId, PlayEventRequest request);
    DashboardDto dashboard(String userId);
    UserEligibilityDto getEligibility(String userId);
}
