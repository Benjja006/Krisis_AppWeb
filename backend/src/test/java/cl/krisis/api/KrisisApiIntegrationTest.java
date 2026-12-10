package cl.krisis.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo") // Keep automated API tests isolated from the developer's real Oracle schema.
class KrisisApiIntegrationTest {
    @Autowired MockMvc mvc;

    @Test void healthAndCatalogAreAvailable() throws Exception {
        mvc.perform(get("/api/v1/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/api/v1/catalog/songs")).andExpect(status().isOk()).andExpect(jsonPath("$.length()", greaterThan(0)));
        mvc.perform(get("/api/v1/catalog/artists")).andExpect(status().isOk()).andExpect(jsonPath("$.length()", greaterThan(0)));
    }

    @Test void userCanRegisterLoginAndCreatePlaylist() throws Exception {
        String email = "test-" + System.nanoTime() + "@krisis.local";
        String register = "{\"username\":\"Test User\",\"email\":\"" + email + "\",\"password\":\"StrongPass123\",\"countryCode\":\"CHL\"}";
        String response = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(register))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.token", not(emptyString()))).andReturn().getResponse().getContentAsString();
        String token = com.jayway.jsonpath.JsonPath.read(response,"$.token");
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"" + email + "\",\"password\":\"StrongPass123\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.token", not(emptyString())));
        mvc.perform(post("/api/v1/playlists").header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"Mi playlist\",\"description\":\"Prueba\",\"publicPlaylist\":false,\"collaborative\":false}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.title").value("Mi playlist"));
        mvc.perform(get("/api/v1/users/me").header("Authorization","Bearer "+token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
    }

    @Test void playlistCanManageCatalogSongsAndFavorites() throws Exception {
        String email = "library-" + System.nanoTime() + "@krisis.local";
        String register = "{\"username\":\"Library User\",\"email\":\"" + email + "\",\"password\":\"StrongPass123\"}";
        String response = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(register))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String token = com.jayway.jsonpath.JsonPath.read(response, "$.token");
        String playlist = mvc.perform(post("/api/v1/playlists").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Mix\",\"description\":\"Demo\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String playlistId = com.jayway.jsonpath.JsonPath.read(playlist, "$.id");

        mvc.perform(post("/api/v1/playlists/" + playlistId + "/songs/song-001").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.songCount").value(1));
        mvc.perform(delete("/api/v1/playlists/" + playlistId + "/songs/song-001").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.songCount").value(0));
        mvc.perform(post("/api/v1/users/me/favorites/song-001").header("Authorization", "Bearer " + token))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/users/me/favorites").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].songId").value("song-001"));
    }

    @Test void localAudioMetadataFavoritesHistoryAndCloudPlaylistAreSyncedWithoutAudioBytes() throws Exception {
        String email = "local-library-" + System.nanoTime() + "@krisis.local";
        String register = "{\"username\":\"Local Library User\",\"email\":\"" + email + "\",\"password\":\"StrongPass123\"}";
        String response = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(register))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String token = com.jayway.jsonpath.JsonPath.read(response, "$.token");
        String hash = "a".repeat(64);
        String metadata = "[{\"sha256\":\"" + hash + "\",\"fileName\":\"Artist - Local Song.mp3\",\"title\":\"Local Song\",\"artist\":\"Artist\",\"album\":\"\",\"genre\":\"\",\"mimeType\":\"audio/mpeg\",\"sizeBytes\":1024,\"durationSeconds\":120}]";
        mvc.perform(post("/api/v1/users/me/local-tracks/sync").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content(metadata))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].sha256").value(hash))
            .andExpect(jsonPath("$[0].title").value("Local Song"));

        String playlist = mvc.perform(post("/api/v1/playlists").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Local playlist\",\"description\":\"Only local audio\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String playlistId = com.jayway.jsonpath.JsonPath.read(playlist, "$.id");
        mvc.perform(post("/api/v1/playlists/" + playlistId + "/local-tracks/" + hash).header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.localTrackHashes[0]").value(hash))
            .andExpect(jsonPath("$.localTracks[0].title").value("Local Song"))
            .andExpect(jsonPath("$.localTracks[0].sha256").value(hash));
        mvc.perform(post("/api/v1/users/me/local-favorites/" + hash).header("Authorization", "Bearer " + token))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/users/me/local-favorites").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].sha256").value(hash));
        mvc.perform(post("/api/v1/users/me/local-history").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content("{\"sha256\":\"" + hash + "\",\"listenedSeconds\":75}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.listenedSeconds").value(75));
        mvc.perform(get("/api/v1/users/me/local-history").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].sha256").value(hash));
    }

    @Test void registrationValidatesRequiredFieldsAndRejectsDuplicateEmail() throws Exception {
        String email = "duplicate-" + System.nanoTime() + "@krisis.local";
        String valid = "{\"username\":\"Unique User\",\"email\":\"" + email + "\",\"password\":\"StrongPass123\"}";
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(valid))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(valid))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"Short\",\"email\":\"bad-email\",\"password\":\"123\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content("{not-json"))
            .andExpect(status().isBadRequest());
    }

    @Test void membershipAndCosmeticRulesAreExposedByTheApi() throws Exception {
        String email = "member-" + System.nanoTime() + "@krisis.local";
        String register = "{\"username\":\"Member User\",\"email\":\"" + email + "\",\"password\":\"StrongPass123\"}";
        String response = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(register))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String token = com.jayway.jsonpath.JsonPath.read(response, "$.token");

        mvc.perform(get("/api/v1/users/me/eligibility").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.adult").value(false));
        mvc.perform(get("/api/v1/membership/report").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalUsers").isNumber());
        mvc.perform(get("/api/v1/membership/metrics/active-users"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.percentage").isNumber());

        mvc.perform(get("/api/v1/membership/plans"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].code").value("FREE"));
        mvc.perform(post("/api/v1/gamification/cosmetics/cos-frame-gold/purchase").header("Authorization", "Bearer " + token))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.cosmeticId").value("cos-frame-gold"));
        mvc.perform(get("/api/v1/payments/methods").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value("demo-test"));
        mvc.perform(post("/api/v1/payments/checkout").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content("{\"planCode\":\"PREMIUM\",\"paymentMethodId\":\"demo-test\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.membership.planCode").value("PREMIUM"))
            .andExpect(jsonPath("$.transaction.status").value("DEMO_APPROVED"));
        mvc.perform(get("/api/v1/payments/transactions").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].planCode").value("PREMIUM"));
        mvc.perform(post("/api/v1/gamification/cosmetics/cos-frame-gold/purchase").header("Authorization", "Bearer " + token))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.cosmeticId").value("cos-frame-gold"));
    }

    @Test void rankingCanBeFilteredByCountry() throws Exception {
        String email = "ranking-" + System.nanoTime() + "@krisis.local";
        String register = "{\"username\":\"Ranking User\",\"email\":\"" + email + "\",\"password\":\"StrongPass123\",\"countryCode\":\"PER\"}";
        String response = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(register))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String token = com.jayway.jsonpath.JsonPath.read(response, "$.token");
        mvc.perform(post("/api/v1/users/me/history").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content("{\"songId\":\"song-001\",\"listenedSeconds\":240}"))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/gamification/rankings").param("countryCode", "PER").param("limit", "5"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].countryCode").value("PER"))
            .andExpect(jsonPath("$[0].listeningMinutes").value(4));
    }

    @Test void privateEndpointsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/v1/playlists")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/users/me/favorites")).andExpect(status().isUnauthorized());
    }
}
