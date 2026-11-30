package net.pearl.elyby;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Checks whether a given username exists as an official registered Mojang/Microsoft account.
 * Useful for servers to prevent non-Mojang accounts from claiming prominent or existing Mojang usernames.
 */
public final class MojangAccountChecker {

    public static final String MOJANG_LOOKUP_URL =
            "https://api.minecraftservices.com/minecraft/profile/lookup/name/";

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_2)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    // Cache results in-memory to prevent rate-limiting from Mojang API
    private static final Map<String, CachedResult> CACHE = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 10 * 60 * 1000; // 10 minutes

    private record CachedResult(boolean exists, long timestamp) {
        boolean isExpired() {
            return System.currentTimeMillis() - timestamp > CACHE_TTL_MS;
        }
    }

    private MojangAccountChecker() {
    }

    /**
     * Checks if the username exists on official Mojang servers.
     *
     * @param username Minecraft player username
     * @return true if the account is registered on Mojang, false otherwise
     */
    public static boolean existsOnMojang(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }

        String key = username.toLowerCase();
        CachedResult cached = CACHE.get(key);
        if (cached != null && !cached.isExpired()) {
            return cached.exists();
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(MOJANG_LOOKUP_URL + URLEncoder.encode(username, StandardCharsets.UTF_8)))
                    .header("Accept", "application/json")
                    .header("User-Agent", "Pearl-Auth/1.0")
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<Void> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.discarding());
            boolean exists = (response.statusCode() == 200);

            // 200 = exists, 404 / 204 = does not exist
            if (response.statusCode() == 200 || response.statusCode() == 404 || response.statusCode() == 204) {
                CACHE.put(key, new CachedResult(exists, System.currentTimeMillis()));
            }
            return exists;
        } catch (Exception e) {
            // In case of network timeout or API error, return false or cached
            return cached != null && cached.exists();
        }
    }

    /**
     * Asynchronously checks if the username exists on Mojang.
     */
    public static CompletableFuture<Boolean> existsOnMojangAsync(String username) {
        return CompletableFuture.supplyAsync(() -> existsOnMojang(username));
    }
}
