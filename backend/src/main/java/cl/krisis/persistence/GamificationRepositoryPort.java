package cl.krisis.persistence;

import cl.krisis.model.KrisisModels.*;
import java.util.List;

/** Cosmetics, inventory and leaderboard boundary; implemented by Oracle and demo adapters. */
public interface GamificationRepositoryPort {
    List<CosmeticDto> getCosmetics();
    List<InventoryItemDto> getInventory(String userId);
    InventoryItemDto purchaseCosmetic(String userId, String cosmeticId);
    InventoryItemDto equipCosmetic(String userId, String cosmeticId);
    List<RankingEntryDto> getRanking(String countryCode, int limit);
}
