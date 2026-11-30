package net.pearl.elyby;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;

/**
 * Server-side helper to verify incoming player connections against Ely.by
 * as an alternative or supplementary authentication provider.
 */
public final class ElyByServerVerifier {

    private ElyByServerVerifier() {
    }

    /**
     * Generates the standard Minecraft sha1 hex serverId hash used by hasJoined verification.
     * sha1(serverId + sharedSecret + publicKey)
     *
     * @param baseServerId String base serverId (usually empty string "" for modern online-mode auth)
     * @param publicKey Server's RSA public key
     * @param secretKey Shared secret agreed upon during encryption handshake
     * @return Minecraft hex digest format (BigInteger two's complement hex with minus sign if negative)
     */
    public static String computeServerHash(String baseServerId, PublicKey publicKey, SecretKey secretKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            digest.update(baseServerId.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
            digest.update(secretKey.getEncoded());
            digest.update(publicKey.getEncoded());
            return new BigInteger(digest.digest()).toString(16);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-1 digest not available", e);
        }
    }

    /**
     * Verifies the client with Ely.by's session server using default retries.
     */
    public static Optional<GameProfile> verifyAndCreateProfile(String username, String serverIdHash, String clientIp) {
        return verifyAndCreateProfile(username, serverIdHash, clientIp, 0);
    }

    /**
     * Verifies the client with Ely.by's session server with custom retry count.
     *
     * @param username The username attempting to join
     * @param serverIdHash The computed serverId hash
     * @param clientIp The remote IP of the client (optional)
     * @param retries Number of retry attempts on network failure
     * @return Optional containing the verified GameProfile with skin/cape properties, or empty if verification failed.
     */
    public static Optional<GameProfile> verifyAndCreateProfile(String username, String serverIdHash, String clientIp, int retries) {
        Optional<ElyByProfile> result = (retries > 0)
                ? ElyByAuth.retry(retries).hasJoined(username, serverIdHash, clientIp)
                : ElyByAuth.hasJoined(username, serverIdHash, clientIp);

        if (result.isEmpty()) {
            return Optional.empty();
        }

        ElyByProfile elyProfile = result.get();
        UUID uuid = parseUuidWithoutDashes(elyProfile.id());
        GameProfile profile = new GameProfile(uuid, elyProfile.name());

        if (elyProfile.properties() != null) {
            for (ElyByProfile.Property p : elyProfile.properties()) {
                profile.getProperties().put(p.name(), new Property(p.name(), p.value(), p.signature()));
            }
        }

        return Optional.of(profile);
    }

    private static UUID parseUuidWithoutDashes(String rawId) {
        if (rawId == null) {
            return UUID.randomUUID();
        }
        if (rawId.contains("-")) {
            return UUID.fromString(rawId);
        }
        // Insert dashes: 8-4-4-4-12
        String formatted = rawId.replaceFirst(
                "(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)",
                "$1-$2-$3-$4-$5"
        );
        return UUID.fromString(formatted);
    }
}
