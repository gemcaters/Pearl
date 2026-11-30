package net.pearl.elyby;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Client and Server API service for Ely.by authentication, profile, and session management.
 * Includes configurable retry support for robust network handling.
 * Based on Ely.by Minecraft Auth documentation: https://docs.ely.by/en/auth.html
 */
public final class ElyByAuth {

    public static final String AUTH_SERVER = "https://authserver.ely.by";
    public static final String HAS_JOINED_URL = AUTH_SERVER + "/session/hasJoined";
    public static final String JOIN_URL = AUTH_SERVER + "/session/join";
    public static final String PROFILE_URL = AUTH_SERVER + "/api/users/profiles/minecraft/";

    public static final int DEFAULT_RETRIES = 0;
    public static final long DEFAULT_RETRY_DELAY_MS = 250;

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_2)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private static final Gson GSON = new GsonBuilder().create();

    private ElyByAuth() {
    }

    /**
     * Creates a fluent request builder configured with a specified retry count.
     * Example: {@code ElyByAuth.retry(3).hasJoined(username, serverId)}
     *
     * @param retries Number of retry attempts if network request fails
     * @return An ElyByRequestBuilder instance
     */
    public static ElyByRequestBuilder retry(int retries) {
        return new ElyByRequestBuilder(Math.max(0, retries), DEFAULT_RETRY_DELAY_MS);
    }

    /**
     * Creates a fluent request builder with retry count and custom delay between retries.
     */
    public static ElyByRequestBuilder retry(int retries, long delayMs) {
        return new ElyByRequestBuilder(Math.max(0, retries), Math.max(0, delayMs));
    }

    // ==========================================
    // Server-Side Verification (hasJoined)
    // ==========================================

    /**
     * Verifies whether a player has successfully authenticated via Ely.by during server connection.
     */
    public static Optional<ElyByProfile> hasJoined(String username, String serverId) {
        return hasJoined(username, serverId, null, DEFAULT_RETRIES, DEFAULT_RETRY_DELAY_MS);
    }

    /**
     * Verifies player connection with optional IP check.
     */
    public static Optional<ElyByProfile> hasJoined(String username, String serverId, String clientIp) {
        return hasJoined(username, serverId, clientIp, DEFAULT_RETRIES, DEFAULT_RETRY_DELAY_MS);
    }

    /**
     * Verifies player connection with retry count and retry delay.
     */
    public static Optional<ElyByProfile> hasJoined(String username, String serverId, String clientIp, int retries, long delayMs) {
        return executeWithRetry(retries, delayMs, () -> {
            try {
                StringBuilder query = new StringBuilder(HAS_JOINED_URL)
                        .append("?username=").append(URLEncoder.encode(username, StandardCharsets.UTF_8))
                        .append("&serverId=").append(URLEncoder.encode(serverId, StandardCharsets.UTF_8));

                if (clientIp != null && !clientIp.isBlank()) {
                    query.append("&ip=").append(URLEncoder.encode(clientIp, StandardCharsets.UTF_8));
                }

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(query.toString()))
                        .header("Accept", "application/json")
                        .header("User-Agent", "Pearl-ElyBy/1.0")
                        .timeout(Duration.ofSeconds(10))
                        .GET()
                        .build();

                HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200 && response.body() != null && !response.body().isBlank()) {
                    ElyByProfile profile = GSON.fromJson(response.body(), ElyByProfile.class);
                    return Optional.ofNullable(profile);
                }
            } catch (Exception ignored) {
            }
            return Optional.empty();
        });
    }

    /**
     * Asynchronously verifies whether a player has joined via Ely.by.
     */
    public static CompletableFuture<Optional<ElyByProfile>> hasJoinedAsync(String username, String serverId, String clientIp) {
        return hasJoinedAsync(username, serverId, clientIp, DEFAULT_RETRIES, DEFAULT_RETRY_DELAY_MS);
    }

    public static CompletableFuture<Optional<ElyByProfile>> hasJoinedAsync(String username, String serverId, String clientIp, int retries, long delayMs) {
        return CompletableFuture.supplyAsync(() -> hasJoined(username, serverId, clientIp, retries, delayMs));
    }

    // ==========================================
    // Client-Side Session Joining (join)
    // ==========================================

    /**
     * Informs Ely.by that the client wants to join a server with the specified serverId hash.
     */
    public static boolean join(String accessToken, String selectedProfile, String serverId) {
        return join(accessToken, selectedProfile, serverId, DEFAULT_RETRIES, DEFAULT_RETRY_DELAY_MS);
    }

    public static boolean join(String accessToken, String selectedProfile, String serverId, int retries, long delayMs) {
        Boolean result = executeWithRetry(retries, delayMs, () -> {
            try {
                Map<String, String> body = Map.of(
                        "accessToken", accessToken,
                        "selectedProfile", selectedProfile,
                        "serverId", serverId
                );

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(JOIN_URL))
                        .header("Content-Type", "application/json")
                        .header("User-Agent", "Pearl-ElyBy/1.0")
                        .timeout(Duration.ofSeconds(10))
                        .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
                        .build();

                HttpResponse<Void> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.discarding());
                if (response.statusCode() == 204 || response.statusCode() == 200) {
                    return Boolean.TRUE;
                }
            } catch (Exception ignored) {
            }
            return null;
        });
        return Boolean.TRUE.equals(result);
    }

    public static CompletableFuture<Boolean> joinAsync(String accessToken, String selectedProfile, String serverId) {
        return joinAsync(accessToken, selectedProfile, serverId, DEFAULT_RETRIES, DEFAULT_RETRY_DELAY_MS);
    }

    public static CompletableFuture<Boolean> joinAsync(String accessToken, String selectedProfile, String serverId, int retries, long delayMs) {
        return CompletableFuture.supplyAsync(() -> join(accessToken, selectedProfile, serverId, retries, delayMs));
    }

    // ==========================================
    // Profile Query
    // ==========================================

    /**
     * Looks up user profile by username on Ely.by.
     */
    public static Optional<ElyByProfile> getProfile(String username) {
        return getProfile(username, DEFAULT_RETRIES, DEFAULT_RETRY_DELAY_MS);
    }

    public static Optional<ElyByProfile> getProfile(String username, int retries, long delayMs) {
        return executeWithRetry(retries, delayMs, () -> {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(PROFILE_URL + URLEncoder.encode(username, StandardCharsets.UTF_8)))
                        .header("Accept", "application/json")
                        .header("User-Agent", "Pearl-ElyBy/1.0")
                        .timeout(Duration.ofSeconds(10))
                        .GET()
                        .build();

                HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200 && response.body() != null && !response.body().isBlank()) {
                    ElyByProfile profile = GSON.fromJson(response.body(), ElyByProfile.class);
                    return Optional.ofNullable(profile);
                }
            } catch (Exception ignored) {
            }
            return Optional.empty();
        });
    }

    // ==========================================
    // Internal Retry Runner
    // ==========================================

    private static <T> T executeWithRetry(int retries, long delayMs, Supplier<T> operation) {
        int attempts = 0;
        while (true) {
            T result = operation.get();
            if (result instanceof Optional<?> opt && opt.isPresent()) {
                return result;
            }
            if (result != null && !(result instanceof Optional<?>)) {
                return result;
            }

            if (attempts >= retries) {
                return result;
            }

            attempts++;
            if (delayMs > 0) {
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return result;
                }
            }
        }
    }

    /**
     * Fluent helper builder returned by {@link ElyByAuth#retry(int)}.
     */
    public static final class ElyByRequestBuilder {
        private final int retries;
        private final long delayMs;

        private ElyByRequestBuilder(int retries, long delayMs) {
            this.retries = retries;
            this.delayMs = delayMs;
        }

        public Optional<ElyByProfile> hasJoined(String username, String serverId) {
            return ElyByAuth.hasJoined(username, serverId, null, retries, delayMs);
        }

        public Optional<ElyByProfile> hasJoined(String username, String serverId, String clientIp) {
            return ElyByAuth.hasJoined(username, serverId, clientIp, retries, delayMs);
        }

        public CompletableFuture<Optional<ElyByProfile>> hasJoinedAsync(String username, String serverId, String clientIp) {
            return ElyByAuth.hasJoinedAsync(username, serverId, clientIp, retries, delayMs);
        }

        public boolean join(String accessToken, String selectedProfile, String serverId) {
            return ElyByAuth.join(accessToken, selectedProfile, serverId, retries, delayMs);
        }

        public CompletableFuture<Boolean> joinAsync(String accessToken, String selectedProfile, String serverId) {
            return ElyByAuth.joinAsync(accessToken, selectedProfile, serverId, retries, delayMs);
        }

        public Optional<ElyByProfile> getProfile(String username) {
            return ElyByAuth.getProfile(username, retries, delayMs);
        }
    }
}
