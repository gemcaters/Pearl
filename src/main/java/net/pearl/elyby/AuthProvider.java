package net.pearl.elyby;

/**
 * Describes a Yggdrasil-compatible session provider that can answer
 * `GET <checkUrl>?username=..&serverId=..[&ip=..]` ("has this player joined?").
 */
public interface AuthProvider {

    /**
     * Unique identifier for this provider (e.g. "elyby").
     */
    String getId();

    /**
     * Human-readable display name for logs and diagnostics.
     */
    String getDisplayName();

    /**
     * The provider's `hasJoined` verification URL endpoint.
     */
    String getCheckUrl();

    /**
     * Optional URL template for fetching signed profile properties (textures).
     * `{0}` is replaced with the player's username. `null` = use properties from hasJoined response.
     */
    default String getPropertyUrl() {
        return null;
    }
}
