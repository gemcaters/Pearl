package net.pearl.elyby;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

/**
 * Gives accounts from alternative auth providers (like Ely.by) their own collision-free UUID namespace.
 *
 * The provider's real UUID is hashed with the provider ID and encoded as a Version-8 (custom) UUID:
 * <ul>
 *   <li>Deterministic: The same account always maps to the same UUID.</li>
 *   <li>Collision-free: Cannot collide with Mojang UUIDs (v4) or offline-mode UUIDs (v3).</li>
 *   <li>Identifiable: {@link #isForeign(UUID)} returns true for mapped UUIDs.</li>
 * </ul>
 */
public final class ProviderUuids {

    private static final int FOREIGN_VERSION = 8;

    private ProviderUuids() {
    }

    /**
     * Maps an original provider UUID and providerId to a deterministic Version-8 UUID.
     *
     * @param providerId Identifier of the provider (e.g. "elyby")
     * @param original   The original UUID returned by the auth server
     * @return A Version-8 UUID
     */
    public static UUID map(String providerId, UUID original) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] hash = sha.digest((providerId + ":" + original).getBytes(StandardCharsets.UTF_8));
            hash[6] = (byte) ((hash[6] & 0x0f) | (FOREIGN_VERSION << 4));
            hash[8] = (byte) ((hash[8] & 0x3f) | 0x80);
            ByteBuffer buffer = ByteBuffer.wrap(hash);
            return new UUID(buffer.getLong(), buffer.getLong());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm must be available in JVM", e);
        }
    }

    /**
     * Checks if a given UUID was produced by {@link #map} (Version-8 custom UUID).
     */
    public static boolean isForeign(UUID uuid) {
        return uuid != null && uuid.version() == FOREIGN_VERSION;
    }
}
